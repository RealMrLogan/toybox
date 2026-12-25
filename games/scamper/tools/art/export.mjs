// Bakes soft shading into the vertex colours and writes every .glb into the app's assets, plus the manifest its tests read.
// Usage: node tools/art/export.mjs [id ...]   With ids, only those files are rebuilt and the manifest is left alone.
import { mkdirSync, writeFileSync } from 'node:fs';
import { availableParallelism } from 'node:os';
import { basename } from 'node:path';
import { Worker, isMainThread, parentPort, workerData } from 'node:worker_threads';
import { MODELS, ZONES, buildModel } from './models.mjs';
import { RUNNERS, PIVOTS, PARENTS, CLIPS, HAT_SEATS } from './runners.mjs';
import { fitted, unit } from './builder.mjs';

const RAYS = 40;
const SHADE = 0.36; // how dark a fully enclosed corner gets

// Directions spread evenly over a sphere.
const DIRS = Array.from({ length: RAYS * 2 }, (_, i) => {
  const y = 1 - (2 * i + 1) / (RAYS * 2);
  const a = i * 2.399963;
  const r = Math.sqrt(1 - y * y);
  return [Math.cos(a) * r, y, Math.sin(a) * r];
});

function occlusion(tris, reach, ground) {
  const faces = tris.map(({ p: [a, b, c] }) => {
    const m = [0, 1, 2].map((i) => (a[i] + b[i] + c[i]) / 3);
    return { a, e1: b.map((v, i) => v - a[i]), e2: c.map((v, i) => v - a[i]), m, r: Math.max(...[a, b, c].map((q) => Math.hypot(q[0] - m[0], q[1] - m[1], q[2] - m[2]))) };
  });
  const hit = ([ox, oy, oz], [dx, dy, dz], near) => near.some(({ a, e1, e2 }) => {
    const [px, py, pz] = [dy * e2[2] - dz * e2[1], dz * e2[0] - dx * e2[2], dx * e2[1] - dy * e2[0]];
    const det = e1[0] * px + e1[1] * py + e1[2] * pz;
    if (Math.abs(det) < 1e-12) return false;
    const [tx, ty, tz] = [ox - a[0], oy - a[1], oz - a[2]];
    const u = (tx * px + ty * py + tz * pz) / det;
    if (u < 0 || u > 1) return false;
    const [qx, qy, qz] = [ty * e1[2] - tz * e1[1], tz * e1[0] - tx * e1[2], tx * e1[1] - ty * e1[0]];
    const v = (dx * qx + dy * qy + dz * qz) / det;
    if (v < 0 || u + v > 1) return false;
    const t = (e2[0] * qx + e2[1] * qy + e2[2] * qz) / det;
    return t > 0 && t < reach;
  });
  const cache = new Map();
  return (p, n, centre) => {
    const key = [...p, ...n].map((v) => v.toFixed(4)).join();
    if (cache.has(key)) return cache.get(key);
    // Sample slightly inside the face, so touching parts do not blacken a whole wall.
    const o = p.map((v, i) => v + (centre[i] - v) * 0.12 + n[i] * reach * 0.02);
    const near = faces.filter((f) => Math.hypot(f.m[0] - o[0], f.m[1] - o[1], f.m[2] - o[2]) < reach + f.r);
    let blocked = 0, total = 0;
    for (const d of DIRS) {
      const w = d[0] * n[0] + d[1] * n[1] + d[2] * n[2];
      if (w <= 0.05) continue;
      total += w;
      if ((ground && d[1] < 0 && o[1] / -d[1] < reach) || hit(o, d, near)) blocked += w;
    }
    const open = 1 - blocked / total;
    cache.set(key, open);
    return open;
  };
}

const pad4 = (n) => Math.ceil(n / 4) * 4;

// Collects typed arrays into one binary chunk with its glTF views and accessors.
class Chunk {
  size = 0; parts = []; views = []; accessors = [];
  add(array, type, componentType, { target, bounds, normalized } = {}) {
    const bytes = Buffer.from(array.buffer, array.byteOffset, array.byteLength);
    const width = { SCALAR: 1, VEC3: 3, VEC4: 4 }[type];
    this.views.push({ buffer: 0, byteOffset: this.size, byteLength: bytes.length, ...(target && { target }) });
    const accessor = { bufferView: this.views.length - 1, componentType, count: array.length / width, type, ...(normalized && { normalized }) };
    if (bounds) for (const [key, pick] of [['min', Math.min], ['max', Math.max]]) {
      accessor[key] = Array.from({ length: width }, (_, k) => array.reduce((m, v, i) => (i % width === k ? pick(m, v) : m), array[k]));
    }
    this.accessors.push(accessor);
    this.parts.push(bytes, Buffer.alloc(pad4(bytes.length) - bytes.length));
    this.size += pad4(bytes.length);
    return this.accessors.length - 1;
  }
}

function addMesh(chunk, name, tris, shade, pivot = [0, 0, 0]) {
  const index = new Map(), verts = [], indices = [];
  for (const t of tris) {
    const centre = [0, 1, 2].map((i) => (t.p[0][i] + t.p[1][i] + t.p[2][i]) / 3);
    for (let k = 0; k < 3; k++) {
      const s = 1 - SHADE * (1 - t.glow) * (1 - shade(t.p[k], t.n[k], centre));
      const color = [...t.c[k].map((v) => Math.round(Math.min(1, v * s) * 255)), Math.round(t.glow * 255)];
      const n = unit(t.n[k]);
      const key = [...t.p[k].map((v) => v.toFixed(4)), ...n.map((v) => v.toFixed(2)), ...color].join();
      if (!index.has(key)) { index.set(key, verts.length); verts.push({ p: t.p[k].map((v, i) => v - pivot[i]), n, color }); }
      indices.push(index.get(key));
    }
  }
  if (verts.length > 65535) throw new Error(`${name}: too many vertices for 16-bit indices`);
  const attributes = {
    POSITION: chunk.add(Float32Array.from(verts.flatMap((v) => v.p)), 'VEC3', 5126, { target: 34962, bounds: true }),
    NORMAL: chunk.add(Float32Array.from(verts.flatMap((v) => v.n)), 'VEC3', 5126, { target: 34962 }),
    COLOR_0: chunk.add(Uint8Array.from(verts.flatMap((v) => v.color)), 'VEC4', 5121, { target: 34962, normalized: true }),
  };
  return { name, primitives: [{ attributes, indices: chunk.add(Uint16Array.from(indices), 'SCALAR', 5123, { target: 34963 }), material: 0 }] };
}

function glbFile(chunk, { nodes, roots, meshes, animations }) {
  const bin = Buffer.concat(chunk.parts);
  let json = JSON.stringify({
    asset: { version: '2.0', generator: 'scamper art tools' },
    scene: 0, scenes: [{ nodes: roots }], nodes, meshes,
    materials: [{ name: 'vertex-colour', pbrMetallicRoughness: { metallicFactor: 0, roughnessFactor: 1 } }],
    ...(animations && { animations }),
    buffers: [{ byteLength: bin.length }], bufferViews: chunk.views, accessors: chunk.accessors,
  });
  json = Buffer.from(json.padEnd(pad4(json.length)));
  const head = Buffer.alloc(20), mid = Buffer.alloc(8);
  head.write('glTF'); head.writeUInt32LE(2, 4); head.writeUInt32LE(28 + json.length + bin.length, 8); head.writeUInt32LE(json.length, 12); head.write('JSON', 16);
  mid.writeUInt32LE(bin.length, 0); mid.write('BIN\0', 4);
  return Buffer.concat([head, json, mid, bin]);
}

const root = new URL('../../app/src/', import.meta.url).pathname;
const assets = root + 'main/assets/models/';
const round = (v) => Math.round(v * 1000) / 1000;
const save = (file, bytes) => { mkdirSync(assets, { recursive: true }); writeFileSync(assets + basename(file), bytes); };
const extent = (tris) => { const pts = tris.flatMap((t) => t.p); return [0, 1, 2].map((i) => [pts.reduce((m, p) => Math.min(m, p[i]), Infinity), pts.reduce((m, p) => Math.max(m, p[i]), -Infinity)]); };
// Height is what stands above y = 0; stems and roots may reach a little below the ground.
const sizes = (tris) => { const [[x0, x1], [, height], [z0, z1]] = extent(tris).map((r) => r.map(round)); const [width, depth] = [round(x1 - x0), round(z1 - z0)]; return { width, height, depth, triangles: tris.length }; };

function exportModel({ build, limit, shade = 'ground', reach, ...facts }) {
  const { tris } = buildModel({ build, limit });
  if (tris.length > limit) throw new Error(`${facts.id}: ${tris.length} triangles, over its limit of ${limit}`);
  const [w, h, d] = Object.values(sizes(tris));
  const light = shade === 'none' ? () => 1 : occlusion(tris, reach ?? Math.min(1.4, Math.max(w, h, d) * 0.35), shade === 'ground');
  const chunk = new Chunk();
  const mesh = addMesh(chunk, facts.id, tris, light);
  const file = `${facts.zone ?? facts.group}/${facts.id}.glb`;
  save(file, glbFile(chunk, { nodes: [{ mesh: 0, name: facts.id }], roots: [0], meshes: [mesh] }));
  return { ...facts, ...sizes(tris), file };
}

// Rotations are written as unit quaternions: lean (z), then tip (x), then turn (y).
const quaternion = (degrees) => {
  const [[cx, sx], [cy, sy], [cz, sz]] = degrees.map((d) => [Math.cos((d * Math.PI) / 360), Math.sin((d * Math.PI) / 360)]);
  const mul = ([ax, ay, az, aw], [bx, by, bz, bw]) => [aw * bx + ax * bw + ay * bz - az * by, aw * by - ax * bz + ay * bw + az * bx, aw * bz + ax * by - ay * bx + az * bw, aw * bw - ax * bx - ay * by - az * bz];
  return mul(mul([0, sy, 0, cy], [sx, 0, 0, cx]), [0, 0, sz, cz]);
};
const RUNNER_LIMIT = 3000, FRAMES_PER_SECOND = 30;

function exportRunner({ id, name, build }) {
  let parts;
  fitted(RUNNER_LIMIT, () => { parts = build(); return { tris: Object.values(parts).flatMap((p) => p.tris) }; });
  const names = ['body', ...Object.keys(parts).filter((n) => n !== 'body')];
  const tris = names.flatMap((n) => parts[n].tris);
  if (tris.length > RUNNER_LIMIT) throw new Error(`${id}: ${tris.length} triangles, over its limit of ${RUNNER_LIMIT}`);
  const light = occlusion(tris, 0.3, false), chunk = new Chunk();
  const meshes = names.map((n) => addMesh(chunk, n, parts[n].tris, light, PIVOTS[n]));
  const rest = (n) => PIVOTS[n].map((v, i) => round(v - (PARENTS[n] ? PIVOTS[PARENTS[n]][i] : 0)));
  const nodes = names.map((n, i) => {
    const children = names.flatMap((c, k) => (PARENTS[c] === n ? [k] : []));
    return { name: n, mesh: i, translation: rest(n), ...(children.length && { children }) };
  });
  const animations = CLIPS.map((clip) => {
    const count = Math.round(clip.seconds * FRAMES_PER_SECOND) + 1;
    const poses = Array.from({ length: count }, (_, i) => clip.pose(i / (count - 1), id));
    const input = chunk.add(Float32Array.from(poses, (_, i) => (i / (count - 1)) * clip.seconds), 'SCALAR', 5126, { bounds: true });
    const samplers = [], channels = [];
    const track = (node, path, values, type) => { samplers.push({ input, output: chunk.add(Float32Array.from(values), type, 5126), interpolation: 'LINEAR' }); channels.push({ sampler: samplers.length - 1, target: { node, path } }); };
    names.forEach((n, i) => {
      let last = null;
      track(i, 'rotation', poses.flatMap((p) => {
        let q = quaternion(p[n]?.r ?? [0, 0, 0]);
        if (last && q.reduce((s, v, k) => s + v * last[k], 0) < 0) q = q.map((v) => -v); // take the short way round
        return (last = q);
      }), 'VEC4');
      track(i, 'translation', poses.flatMap((p) => rest(n).map((v, k) => v + (p[n]?.t?.[k] ?? 0))), 'VEC3');
    });
    return { name: clip.id, samplers, channels };
  });
  const file = `runners/${id}.glb`;
  save(file, glbFile(chunk, { nodes, roots: names.flatMap((n, i) => (PARENTS[n] ? [] : [i])), meshes, animations }));
  return { id, name, group: 'runners', ...sizes(tris), clips: CLIPS.map(({ id: clip, seconds, loop }) => ({ id: clip, seconds, loop })), file };
}

const only = process.argv.slice(2);
const jobs = [...RUNNERS.map((r) => [exportRunner, r]), ...MODELS.map((m) => [exportModel, m])].filter(([, m]) => !only.length || only.includes(m.id));
if (!isMainThread) {
  const { start, stride } = workerData;
  for (let i = start; i < jobs.length; i += stride) parentPort.postMessage([i, jobs[i][0](jobs[i][1])]);
} else {
  const stride = Math.min(availableParallelism(), 8), models = [];
  await Promise.all(Array.from({ length: stride }, (_, start) => new Promise((done, fail) => {
    new Worker(new URL(import.meta.url), { workerData: { start, stride }, argv: only })
      .on('message', ([i, entry]) => { models[i] = entry; }).on('error', fail).on('exit', done);
  })));
  const rows = (list) => `[\n${list.map((m) => '  ' + JSON.stringify(m)).join(',\n')}\n]`;
  if (!only.length) writeFileSync(root + 'test/resources/manifest.json', `{\n"zones": ${rows(ZONES)},\n"models": ${rows(models)},\n"seats": ${JSON.stringify(HAT_SEATS)}\n}\n`);
  console.log(`${models.length} models, ${models.reduce((s, m) => s + m.triangles, 0)} triangles`);
}
