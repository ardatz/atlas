#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;

void main() {
    if (tint.a > 0.5 && texture(Sampler0, uv).a < 0.4) {
        discard;
    }
}
