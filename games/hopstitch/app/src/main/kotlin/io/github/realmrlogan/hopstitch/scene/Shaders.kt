package io.github.realmrlogan.hopstitch.scene

/** The stitches are stored darker than they are, so that the highlights fit. */
private const val BRIGHT = "1.39"

/** The light and the way things fade out up the blanket. */
private const val WORLD = """
uniform mat4 uView;
uniform vec3 uSun;
uniform vec3 uShade;
uniform vec2 uFade;                    // the z where things start to fade, and where they are gone
const vec3 SUN = normalize(vec3(-0.5, 1.0, 0.42));

vec3 lit(vec3 n) {
    float sun = max(dot(n, SUN) * 0.85 + 0.15, 0.0); // wool is soft: the light creeps round it
    return mix(uShade, uSun, 0.52 + 0.24 * n.y) * 0.80 + uSun * sun * 0.34;
}

float fade(float z) { return clamp((uFade.x - z) / (uFade.x - uFade.y), 0.0, 1.0); }
"""

/**
 * Many of one thing. A corner's colour says in its alpha how it's painted, as 32 times: 1 to take the copy's colour,
 * 2 for smooth instead of knitted, 4 to glow. With SHADOW defined, flattens it on to the ground away from the sun.
 */
internal const val THING_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec4 aNormal;
layout(location = 2) in vec4 aColor;
layout(location = 3) in vec4 aPlace;   // x, y, z, turn about y
layout(location = 4) in vec4 aShape;   // lean about x, lean about z, width, height
layout(location = 5) in vec4 aTint;    // red, green, blue, the height of the ground below
layout(location = 6) in vec2 aStitch;
$WORLD
out vec3 vColor;
out vec3 vStitch;                      // place on the stitches, and how much they show
out float vFade;

vec3 turn(vec3 p) {
    float c = cos(aShape.x), s = sin(aShape.x);
    p.yz = vec2(c * p.y - s * p.z, s * p.y + c * p.z);
    c = cos(aShape.y); s = sin(aShape.y);
    p.xy = vec2(c * p.x - s * p.y, s * p.x + c * p.y);
    c = cos(aPlace.w); s = sin(aPlace.w);
    p.xz = vec2(c * p.x + s * p.z, c * p.z - s * p.x);
    return p;
}

void main() {
    vec3 at = turn(aPosition * aShape.zwz) + aPlace.xyz;
#ifdef SHADOW
    float up = max(at.y - aTint.w, 0.0);
    at = vec3(at.x - SUN.x / SUN.y * up, aTint.w + 0.015, at.z - SUN.z / SUN.y * up);
#else
    int how = int(aColor.a * 255.0 / 32.0 + 0.5);
    vec3 paint = (how & 1) != 0 ? aColor.rgb * aTint.rgb : aColor.rgb;
    vec3 n = turn(normalize(aNormal.xyz / aShape.zwz));
    // Fluff catches the light at the edges.
    float edge = 1.0 - max(dot(n, vec3(0.0, 0.70, 0.71)), 0.0);
    vec3 light = lit(n) + ((how & 2) != 0 ? 0.0 : 0.16 * edge * edge);
    vColor = (how & 4) != 0 ? paint : paint * light;
    vStitch = vec3(aStitch, (how & 2) != 0 ? 0.0 : 1.0);
#endif
    vFade = fade(at.z);
    gl_Position = uView * vec4(at, 1.0);
}
"""

internal const val THING_FRAGMENT = """#version 300 es
precision mediump float;
in vec3 vColor;
in highp vec3 vStitch;
in float vFade;
uniform sampler2D uStitches;
uniform vec3 uFar;
uniform float uAlpha;
out vec4 color;
void main() {
    vec3 wool = texture(uStitches, vStitch.xy).rgb * $BRIGHT;
    color = vec4(mix(vColor * mix(vec3(1.0), wool, vStitch.z), uFar, vFade), uAlpha);
}
"""

/** Rows of the ground: each is a strip of one picture. */
internal const val GROUND_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec4 aNormal;
layout(location = 3) in vec4 aPlace;   // how far its pattern has slid, height, z, which strip of the picture
layout(location = 4) in vec4 aShape;   // its left end, its right end, brightness, unused
$WORLD
out vec3 vLight;
out vec2 vStitch;
out float vFade;
void main() {
    vec3 at = vec3(mix(aShape.x, aShape.y, aPosition.x), aPosition.y + aPlace.y, aPosition.z + aPlace.z);
    vLight = lit(normalize(aNormal.xyz)) * aShape.z;
    vStitch = vec2((at.x + aPlace.x) / 4.0, (aPlace.w + clamp(aPosition.z + 0.5, 0.02, 0.98)) / 8.0);
    vFade = fade(at.z);
    gl_Position = uView * vec4(at, 1.0);
}
"""

internal const val GROUND_FRAGMENT = """#version 300 es
precision mediump float;
in vec3 vLight;
in highp vec2 vStitch;
in float vFade;
uniform sampler2D uStitches;
uniform vec3 uFar;
out vec4 color;
void main() { color = vec4(mix(texture(uStitches, vStitch).rgb * vLight, uFar, vFade), 1.0); }
"""

internal const val SHADOW_FRAGMENT = """#version 300 es
precision mediump float;
in float vFade;
uniform vec4 uShadow;
out vec4 color;
void main() { color = vec4(uShadow.rgb, uShadow.a * (1.0 - vFade)); }
"""
