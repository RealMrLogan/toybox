package io.github.realmrlogan.skidderwink.scene

/** The light, shared by everything. The sun stands behind the player's left shoulder. */
private const val WORLD = """
uniform mat4 uView;
uniform vec3 uLight;
uniform vec3 uShade;
const vec3 SUN = normalize(vec3(-0.5, 1.0, 0.35));

vec3 lit(vec3 n) { return uShade * (0.75 + 0.25 * n.y) + uLight * max(dot(n, SUN), 0.0); }
vec3 flat_(vec3 at) { return vec3(at.xz - SUN.xz / SUN.y * max(at.y, 0.0), 0.0).xzy; }
"""

/** Many of one thing, each with its own place and paints. With SHADOW defined, flattens it onto the table away from the sun. */
internal const val THING_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec4 aNormal;
layout(location = 2) in vec4 aColor;      // alpha: see shapes.py
layout(location = 3) in vec4 aRowX;       // the copy's matrix, row by row
layout(location = 4) in vec4 aRowY;
layout(location = 5) in vec4 aRowZ;
layout(location = 6) in vec4 aFirst;      // its first paint, and how much it glows
layout(location = 7) in vec4 aSecond;     // its second paint
$WORLD
out vec3 vPaint;
out vec3 vLight;
out vec3 vNormal;
out float vShine;
void main() {
    vec4 p = vec4(aPosition, 1.0);
    vec3 at = vec3(dot(aRowX, p), dot(aRowY, p), dot(aRowZ, p));
#ifdef SHADOW
    gl_Position = uView * vec4(flat_(at), 1.0);
#else
    vec3 n = normalize(vec3(dot(aRowX.xyz, aNormal.xyz), dot(aRowY.xyz, aNormal.xyz), dot(aRowZ.xyz, aNormal.xyz)));
    float how = aColor.a * 255.0;
    vPaint = aColor.rgb;
    if (how > 40.0 && how < 100.0) vPaint *= aFirst.rgb;
    else if (how > 100.0 && how < 200.0) vPaint *= aSecond.rgb;
    float glow = how > 200.0 ? 1.0 : aFirst.a;
    vLight = mix(lit(n), vec3(1.0), glow);
    vNormal = n;
    vShine = (how > 20.0 && how < 40.0) || glow > 0.5 ? 0.0 : 0.55;
    gl_Position = uView * vec4(at, 1.0);
#endif
}
"""

internal const val THING_FRAGMENT = """#version 300 es
precision mediump float;
in vec3 vPaint;
in vec3 vLight;
in vec3 vNormal;
in float vShine;
uniform vec3 uGleam;                      // halfway between the sun and the eye
uniform highp vec3 uLight;
out vec4 color;
void main() {
    float g = max(dot(normalize(vNormal), uGleam), 0.0);
    g *= g; g *= g; g *= g; g *= g; g *= g;
    color = vec4(vPaint * vLight + uLight * g * vShine, 1.0);
}
"""

/** The road, and other things made for one track. */
internal const val ROAD_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec4 aNormal;
layout(location = 2) in vec4 aColor;      // alpha: how much light gets there
layout(location = 3) in vec2 aSpot;
$WORLD
out vec2 vSpot;
out vec3 vPaint;
out vec3 vLight;
out vec3 vNormal;
void main() {
#ifdef SHADOW
    gl_Position = uView * vec4(flat_(aPosition), 1.0);
#else
    vec3 n = normalize(aNormal.xyz);
    vSpot = aSpot;
    vPaint = aColor.rgb;
    vLight = lit(n) * aColor.a;
    vNormal = n;
    gl_Position = uView * vec4(aPosition, 1.0);
#endif
}
"""

internal const val ROAD_FRAGMENT = """#version 300 es
precision mediump float;
in vec3 vPaint;
in vec3 vLight;
in vec3 vNormal;
in highp vec2 vSpot;
uniform sampler2D uPicture;
uniform vec3 uGleam;
uniform highp vec3 uLight;
out vec4 color;
void main() {
    float g = max(dot(normalize(vNormal), uGleam), 0.0);
    g *= g; g *= g; g *= g; g *= g;
    vec4 t = texture(uPicture, vSpot);
    color = vec4(t.rgb * mix(vec3(1.0), vPaint, t.a) * vLight + uLight * g * 0.10, 1.0); // clear parts keep their own colour
}
"""

internal const val SHADOW_FRAGMENT = """#version 300 es
precision mediump float;
uniform vec4 uShadow;
out vec4 color;
void main() { color = uShadow; }
"""

/** The table: one picture. */
internal const val TABLE_VERTEX = """#version 300 es
uniform mat4 uView;
uniform vec2 uSize;                       // half of it, across and along: what the picture covers
out vec2 vSpot;
void main() {
    vec2 at = vec2((gl_VertexID & 1) * 2 - 1, (gl_VertexID >> 1) * 2 - 1);
    vSpot = at;                           // the picture is a quarter of the table, and mirrored to all sides
    gl_Position = uView * vec4(at.x * uSize.x, 0.0, at.y * uSize.y, 1.0);
}
"""

internal const val TABLE_FRAGMENT = """#version 300 es
precision mediump float;
in highp vec2 vSpot;
uniform sampler2D uPicture;
uniform vec3 uTint;
out vec4 color;
void main() { color = vec4(texture(uPicture, vSpot).rgb * uTint, 1.0); }
"""

/** Soft round shadows right under the cars. */
internal const val BLOB_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPosition;
layout(location = 2) in vec4 aColor;
layout(location = 3) in vec4 aRowX;
layout(location = 4) in vec4 aRowY;
layout(location = 5) in vec4 aRowZ;
layout(location = 6) in vec4 aFirst;
uniform mat4 uView;
out float vDark;
void main() {
    vec4 p = vec4(aPosition, 1.0);
    vDark = aColor.a * aFirst.a;
    gl_Position = uView * vec4(dot(aRowX, p), dot(aRowY, p), dot(aRowZ, p), 1.0);
}
"""

internal const val BLOB_FRAGMENT = """#version 300 es
precision mediump float;
in float vDark;
uniform vec4 uShadow;
out vec4 color;
void main() { color = vec4(uShadow.rgb, vDark); }
"""
