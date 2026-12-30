#version 330
#extension GL_ARB_separate_shader_objects : require

#include <atlas:stage.glsl>

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// The inside of a portal: a round passage of small tiles that bends gently ahead. It does not turn and nothing in it
// swims; the only movement is forward.

const float RADIUS = 5.2;
const float TILES = 44.0;
const float TILE = 6.2832 * RADIUS / TILES;

vec2 bend(float s) {
    return vec2(sin(s * 0.021) * 5.0 + sin(s * 0.047 + 1.0) * 1.2, cos(s * 0.017) * 3.6 + sin(s * 0.041) * 0.9);
}

void main() {
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 dir = normalize(CamForward.xyz + CamRight.xyz * ndc.x + CamUp.xyz * ndc.y);
    float way = Build.x;
    float light = Build.y;
    vec2 eye = CamPos.xy;
    vec2 home = bend(way);
    float a = max(dot(dir.xy, dir.xy), 0.00001);
    float far = 0.0;
    vec2 off = eye;
    for (int i = 0; i < 6; i++) {
        float b = dot(off, dir.xy);
        float c = dot(off, off) - RADIUS * RADIUS;
        // where the passage has bent out of the ray's way there is only its far end
        float t = c >= 0.0 ? 160.0 : clamp((-b + sqrt(max(b * b - a * c, 0.0))) / a, 0.0, 220.0);
        far = mix(t, far, i > 2 ? 0.4 : 0.0);
        off = eye - (bend(way - dir.z * far) - home);
    }
    vec2 q = off + dir.xy * far;
    float deep = -dir.z * far;
    float s = way + deep;
    float around = atan(q.y, q.x) / 6.2832 + 0.5;
    vec2 tile = vec2(floor(around * TILES), floor(s / TILE));
    vec2 in01 = vec2(fract(around * TILES), fract(s / TILE));
    float turn = (tile.x + 0.5) / TILES * 6.2832;
    vec2 ring = vec2(cos(turn), sin(turn));
    float clear = exp(-deep * 0.035);

    // slow clouds of violet, in whole tiles
    float cloud = vnoise(ring * 1.7 + vec2(tile.y * 0.085, -tile.y * 0.060) + 20.0) * 0.65
            + vnoise(ring * 4.1 + vec2(-tile.y * 0.21, tile.y * 0.17) + 50.0) * 0.35;
    float h = hash2(tile + 0.5);
    vec3 color = mix(vec3(0.020, 0.004, 0.060), vec3(0.34, 0.07, 0.95), smoothstep(0.30, 0.85, cloud));
    color = mix(color, vec3(0.75, 0.14, 1.05), smoothstep(0.62, 0.95, cloud) * 0.7);
    color *= 0.70 + 0.60 * h * clear;
    vec2 edge = abs(in01 - 0.5) * 2.0;
    color *= 1.0 - 0.45 * smoothstep(0.80, 0.98, max(edge.x, edge.y)) * clear;
    // a few tiles shine
    color += vec3(1.10, 0.50, 2.30) * step(0.962, h) * (0.6 + 0.4 * sin(CamPos.w * 1.5 + h * 700.0)) * clear;

    // lanes of light that run ahead
    float lane = hash2(vec2(tile.x, 3.0));
    float run = (s + way * (0.35 + lane * 0.5)) / 26.0 + lane * 7.0;
    float there = step(0.72, hash2(vec2(tile.x, floor(run) + 9.0)));
    float tail = pow(1.0 - fract(run), 5.0);
    color += vec3(1.25, 0.85, 2.60) * there * tail * (1.0 - smoothstep(0.3, 1.0, edge.x)) * (0.35 + 0.65 * clear);

    // the light at the end
    vec3 glow = vec3(0.95, 0.60, 1.90);
    color = mix(color, glow * (0.55 + 1.6 * light), 1.0 - exp(-max(deep - 10.0, 0.0) * mix(0.014, 0.045, light)));
    vec3 ahead = normalize(vec3((bend(way + 70.0) - home) - eye, -70.0));
    float apart = 1.0 - max(dot(dir, ahead), 0.0);
    color += glow * exp(-apart * mix(170.0, 26.0, light)) * mix(1.3, 3.6, light);
    fragColor = vec4(clamp(color, 0.0, 12.0), 1.0);
}
