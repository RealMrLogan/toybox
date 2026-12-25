package io.github.realmrlogan.wigglewatt.scene

/** Flat pictures: glass on the screen, or light on its way to the ground. Colours come already dimmed by how see-through they are. */
const val GLASS_VERTEX = """#version 300 es
layout(location = 0) in vec2 place;
layout(location = 1) in vec2 onSheet;
layout(location = 2) in vec4 tint;
uniform vec4 view; // the middle, and one over half of what fits
out vec2 at;
out lowp vec4 colour;
void main() {
    at = onSheet;
    colour = tint;
    vec2 p = (place - view.xy) * view.zw;
    gl_Position = vec4(p.x, -p.y, 0.0, 1.0);
}"""

/** Whatever is white on the sheet stays white: that's the hot middle of a tube, whatever colour its glass is. */
const val GLASS_FRAGMENT = """#version 300 es
precision mediump float;
uniform sampler2D sheet;
in vec2 at;
in lowp vec4 colour;
out vec4 result;
void main() {
    vec4 t = texture(sheet, at);
    float hot = min(t.r, min(t.g, t.b));
    hot *= hot; hot *= hot;
    result = vec4(t.rgb * colour.rgb + 0.7 * hot * max(colour.r, max(colour.g, colour.b)), t.a * colour.a);
}"""

const val GROUND_VERTEX = """#version 300 es
uniform vec4 view;
out vec2 on;
out vec2 screen;
void main() {
    vec2 p = vec2(gl_VertexID == 1 ? 3.0 : -1.0, gl_VertexID == 2 ? 3.0 : -1.0);
    screen = p * 0.5 + 0.5;
    on = view.xy + vec2(p.x, -p.y) / view.zw;
    gl_Position = vec4(p, 0.0, 1.0);
}"""

/** The ground, lit by nothing but the tubes. Wet places shine. */
const val GROUND_FRAGMENT = """#version 300 es
precision highp float;
uniform sampler2D ground;
uniform sampler2D light;
uniform vec3 dusk;
uniform float size;
in vec2 on;
in vec2 screen;
out vec4 result;
void main() {
    vec4 g = texture(ground, on * 0.0833);
    vec3 l = texture(light, screen).rgb;
    float past = length(on) - size;
    vec3 c = g.rgb * (dusk + l * 1.25) + l * (0.07 + g.a * 0.26);
    result = vec4(c * (past > 0.6 ? max(0.12, 0.5 - past * 0.05) : 1.0), 1.0);
}"""
