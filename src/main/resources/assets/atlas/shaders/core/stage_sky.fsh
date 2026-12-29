#version 330
#extension GL_ARB_separate_shader_objects : require

#include <atlas:stage.glsl>

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

void main() {
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 dir = normalize(CamForward.xyz + CamRight.xyz * ndc.x + CamUp.xyz * ndc.y);
    vec3 color = skyColor(dir);

    // stars come out as the top of the sky darkens
    float night = smoothstep(0.12, 0.01, dot(SkyTop.rgb, vec3(0.3, 0.5, 0.2)));
    if (night > 0.0 && dir.y > 0.02) {
        vec2 p = dir.xz / (dir.y + 0.35) * 70.0;
        vec2 cell = floor(p);
        float h = hash2(cell);
        vec2 off = abs(fract(p) - 0.5);
        float size = 0.10 + 0.20 * fract(h * 57.0);
        if (h > 0.955 && max(off.x, off.y) < size) {
            float twinkle = 0.6 + 0.4 * sin(CamPos.w * (1.0 + h * 3.0) + h * 90.0);
            color += vec3(0.8, 0.9, 1.0) * night * twinkle * (h - 0.955) * 40.0 * smoothstep(0.02, 0.25, dir.y);
        }
    }
    // a square sun, as it should be
    vec3 side = normalize(cross(SunDir.xyz, vec3(0.0, 1.0, 0.0)));
    vec3 up = cross(side, SunDir.xyz);
    float ahead = dot(dir, SunDir.xyz);
    if (ahead > 0.0) {
        vec2 s = abs(vec2(dot(dir, side), dot(dir, up)) / ahead);
        float edge = max(s.x, s.y);
        color += SunColor.rgb * (smoothstep(0.052, 0.049, edge) * 5.0 + exp(-edge * 16.0) * 0.35);
    }
    // clouds in one flat layer, cut into squares
    float rise = FogLayer.w - CamPos.y;
    if (dir.y * rise > 0.0 && abs(dir.y) > 0.015) {
        float far = rise / dir.y;
        vec2 p = CamPos.xz + dir.xz * far + vec2(CamPos.w * 1.2, 0.0);
        vec2 c = floor(p / 9.0);
        float shape = vnoise(c * 0.16) * 0.65 + vnoise(c * 0.45 + 7.0) * 0.35;
        float cover = step(0.56, shape) * exp(-far * 0.0022);
        float thick = smoothstep(0.56, 0.8, shape);
        vec3 cloud = mix(SkyLow.rgb * 1.1 + SunColor.rgb * 0.28, SkyTop.rgb * 0.7 + SunColor.rgb * 0.10, thick * 0.7);
        color = mix(color, cloud, cover * 0.72);
    }
    float low = clamp(-dir.y * 6.0 + 0.25, 0.0, 1.0);
    color = mix(color, FogColor.rgb, low * clamp(FogColor.w * 160.0, 0.0, 1.0));
    fragColor = vec4(color, 1.0);
}
