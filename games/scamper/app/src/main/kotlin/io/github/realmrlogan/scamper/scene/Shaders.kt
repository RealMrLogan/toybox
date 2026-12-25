package io.github.realmrlogan.scamper.scene

/** The light, the mist and the curve of the ground, shared by everything that stands on it. */
private const val WORLD = """
uniform mat4 uView;
uniform vec3 uSky;
uniform vec3 uShade;
uniform float uMist;                   // how far away everything has faded into it
const vec3 SUN = normalize(vec3(-0.45, 1.0, 0.55));
const float CURVE = 0.0016;            // the trail bends away over the horizon

vec4 seen(vec3 at) {
    at.y -= CURVE * at.z * at.z;
    return uView * vec4(at, 1.0);
}

vec3 lit(vec3 paint, float glow, vec3 n) {
    float sun = max(dot(n, SUN), 0.0);
    vec3 light = mix(uShade, uSky, 0.6 + 0.2 * n.y) * 0.8 + uSky * sun * 0.42;
    return paint * mix(light, vec3(1.0), glow);
}

float mist(float z) {
    float far = clamp((-z - uMist * 0.35) / (uMist * 0.65), 0.0, 1.0);
    return far * far;
}
"""

/** Many of one thing. With SHADOW defined, flattens it onto the ground away from the sun. */
internal const val THING_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec4 aNormal;
layout(location = 2) in vec4 aColor;
layout(location = 3) in vec4 aPlace;   // x, y, z, turn about y
layout(location = 4) in vec4 aShape;   // scale, roll about x, brightness, unused
$WORLD
out vec3 vColor;
out float vMist;

vec3 turn(vec3 p) {
    float c = cos(aShape.y), s = sin(aShape.y);
    p.yz = vec2(c * p.y - s * p.z, s * p.y + c * p.z);
    c = cos(aPlace.w); s = sin(aPlace.w);
    p.xz = vec2(c * p.x + s * p.z, c * p.z - s * p.x);
    return p;
}

void main() {
    vec3 at = turn(aPosition) * aShape.x + aPlace.xyz;
#ifdef SHADOW
    at.y = max(at.y, 0.0);
    at = vec3(at.xz - SUN.xz / SUN.y * at.y, 0.02).xzy;
#else
    vColor = lit(aColor.rgb, aColor.a, turn(normalize(aNormal.xyz))) * aShape.z;
#endif
    vMist = mist(at.z);
    gl_Position = seen(at);
}
"""

/** One part of the runner. */
internal const val BODY_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec4 aNormal;
layout(location = 2) in vec4 aColor;
uniform mat4 uModel;
uniform float uWarm;                   // the glow of a stampede
$WORLD
out vec3 vColor;
out float vMist;
void main() {
    vec3 n = normalize(mat3(uModel) * aNormal.xyz);
    vColor = mix(lit(aColor.rgb, aColor.a, n), vec3(1.0, 0.72, 0.2), uWarm * (0.35 + 0.65 * (1.0 - abs(n.z))));
    vMist = 0.0;
    gl_Position = seen((uModel * vec4(aPosition, 1.0)).xyz);
}
"""

internal const val PAINT_FRAGMENT = """#version 300 es
precision mediump float;
in vec3 vColor;
in float vMist;
uniform vec3 uFog;
uniform float uAlpha;
out vec4 color;
void main() { color = vec4(mix(vColor, uFog, vMist), uAlpha); }
"""

internal const val SHADOW_FRAGMENT = """#version 300 es
precision mediump float;
in float vMist;
uniform vec4 uShadow;
out vec4 color;
void main() { color = vec4(uShadow.rgb, uShadow.a * (1.0 - vMist)); }
"""

/** The sky: from the mist at the horizon up to its own colour. Three corners cover the screen. */
internal const val SKY_VERTEX = """#version 300 es
out float vUp;
void main() {
    vec2 at = vec2(gl_VertexID == 1 ? 3.0 : -1.0, gl_VertexID == 2 ? 3.0 : -1.0);
    vUp = at.y;
    gl_Position = vec4(at, 1.0, 1.0);
}
"""

internal const val SKY_FRAGMENT = """#version 300 es
precision mediump float;
in float vUp;
uniform vec3 uFog;
uniform vec3 uTop;
uniform float uHorizon;
out vec4 color;
void main() { color = vec4(mix(uFog, uTop, smoothstep(uHorizon, uHorizon + 0.9, vUp)), 1.0); }
"""

/** `#version` has to be the first line, before any `#define`. */
internal fun String.hoistVersion(): String = lines().sortedBy { !it.startsWith("#version") }.joinToString("\n")
