package io.github.realmrlogan.snackhorizon.scene

import io.github.realmrlogan.snackhorizon.play.DARK_DEPTH

/** `#version` has to be the first line, before any `#define`. */
internal fun String.hoistVersion(): String = lines().sortedBy { !it.startsWith("#version") }.joinToString("\n")

/** Stands a model in the stage: stretch, turn, lean, move. With SHADOW defined, flattens it onto the ground away from the sun. */
internal const val THING_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec4 aNormal;
layout(location = 2) in vec4 aColor;
layout(location = 3) in vec4 aPlace;   // x, y, z, yaw
layout(location = 4) in vec4 aLean;    // towards x, towards z, radians, scale
layout(location = 5) in vec4 aTint;    // r, g, b, stretch
uniform mat4 uView;
uniform vec3 uSky;
uniform vec3 uBounce;
out vec3 vColor;
out highp vec2 vGround;

const vec3 SUN = normalize(vec3(-0.45, 1.0, 0.35));

vec3 turn(vec3 p) {
    float c = cos(aPlace.w), s = sin(aPlace.w);
    p.xz = vec2(c * p.x + s * p.z, c * p.z - s * p.x);
    float along = dot(p.xz, aLean.xy);
    float lc = cos(aLean.z), ls = sin(aLean.z);
    p.xz += aLean.xy * (along * lc + p.y * ls - along);
    p.y = p.y * lc - along * ls;
    return p;
}

void main() {
    vec3 at = turn(aPosition * vec3(1.0, aTint.a, 1.0) * aLean.w) + aPlace.xyz;
#ifdef SHADOW
    at.y = max(at.y, 0.0);
    at = vec3(at.xz - SUN.xz / SUN.y * at.y, 0.0).xzy;
    vGround = at.xz;
#else
    vec3 n = normalize(turn(aNormal.xyz));
    float sun = max(dot(n, SUN), 0.0);
    vec3 light = uSky * (0.34 + 0.72 * sun) + uBounce * 0.16 * (1.0 - n.y);
    light = mix(light, vec3(1.0), aColor.a); // glowing paint ignores the sun
    float dark = clamp(1.0 + at.y / float($DARK_DEPTH), 0.0, 1.0);
    vColor = aColor.rgb * aTint.rgb * light * dark * dark;
#endif
    gl_Position = uView * vec4(at, 1.0);
}
"""

internal const val THING_FRAGMENT = """#version 300 es
precision mediump float;
in vec3 vColor;
uniform float uAlpha;
out vec4 color;
void main() { color = vec4(vColor, uAlpha); }
"""

private const val HOLES = """
uniform int uHoleCount;
uniform highp vec4 uHole[5];           // x, z, radius, brightness
"""

internal const val SHADOW_FRAGMENT = """#version 300 es
precision mediump float;
in highp vec2 vGround;
uniform vec4 uShadow;
$HOLES
out vec4 color;
void main() {
    for (int i = 0; i < uHoleCount; i++) {
        highp vec2 d = vGround - uHole[i].xy;
        if (dot(d, d) < uHole[i].z * uHole[i].z) discard;
    }
    color = uShadow;
}
"""

internal const val GROUND_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPosition;
layout(location = 2) in vec4 aColor;
layout(location = 3) in vec4 aPlace;
uniform mat4 uView;
uniform vec3 uTint;
out vec3 vColor;
out highp vec2 vGround;
void main() {
    vec3 at = vec3(aPosition.x, 0.0, aPosition.z) + aPlace.xyz;
    vGround = at.xz;
    vColor = aColor.rgb * uTint;
    gl_Position = uView * vec4(at, 1.0);
}
"""

/** Leaves out the holes, and spills each ring's light onto the ground round it. */
internal const val GROUND_FRAGMENT = """#version 300 es
precision mediump float;
in vec3 vColor;
in highp vec2 vGround;
$HOLES
uniform vec3 uHoleColor[5];
out vec4 color;
void main() {
    vec3 c = vColor;
    for (int i = 0; i < uHoleCount; i++) {
        highp vec2 d = vGround - uHole[i].xy;
        highp float r = uHole[i].z;
        highp float d2 = dot(d, d);
        if (d2 < r * r) discard;
        if (d2 < r * r * 6.0) {
            float away = (sqrt(d2) - r) / (r * 1.45);
            float glow = max(0.0, 1.0 - away);
            c = mix(c, uHoleColor[i], glow * glow * 0.55 * uHole[i].w);
        }
    }
    color = vec4(c, 1.0);
}
"""
