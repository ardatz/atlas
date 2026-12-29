#version 330
#extension GL_ARB_separate_shader_objects : require

#include <atlas:stage.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

layout(location = 0) in vec2 uv;
layout(location = 1) in vec4 tint;
layout(location = 2) in vec4 light;
layout(location = 3) in vec3 world;
layout(location = 4) in vec3 normal;
layout(location = 5) in vec4 modulate;

layout(location = 0) out vec4 fragColor;

float sunlight(vec3 pos, vec3 n) {
    if (SunDir.w <= 0.0) {
        return 0.0;
    }
    vec4 s = SunMat * vec4(pos + n * 0.09, 1.0);
    vec2 at = s.xy * 0.5 + 0.5;
    if (at.x < 0.002 || at.y < 0.002 || at.x > 0.998 || at.y > 0.998) {
        return 1.0;
    }
    float z = CamRight.w > 0.5 ? s.z : s.z * 0.5 + 0.5;
    vec2 texel = 1.0 / vec2(textureSize(Sampler1, 0));
    float lit = 0.0;
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            lit += texture(Sampler1, at + vec2(x, y) * texel).r > z + 0.0009 ? 0.0 : 1.0;
        }
    }
    return lit / 9.0;
}

void main() {
    int kind = int(light.a + 0.5);
    vec4 tex = texture(Sampler0, uv);
    if (tint.a > 0.5 && tex.a < 0.4 && kind != 2) {
        discard;
    }
    vec3 albedo = pow(tex.rgb, vec3(2.2)) * pow(tint.rgb, vec3(2.2));
    if (tint.a < 0.5 && tex.a < 0.4) {
        albedo = pow(tint.rgb, vec3(2.2)) * 0.035;
    }
    vec3 n = normalize(normal);
    float flicker = 0.93 + 0.07 * sin(CamPos.w * 9.0 + world.x) * sin(CamPos.w * 5.3 + world.z);
    float ao = light.b;
    float open = light.g * light.g;
    float toSun = max(dot(n, SunDir.xyz), 0.0);
    if (kind == 1) {
        toSun = mix(toSun, 0.72, 0.65);
    }
    float shade = toSun > 0.0 ? sunlight(world, n) * SunDir.w * smoothstep(0.1, 0.7, light.g) : 0.0;
    vec3 ambient = mix(SkyLow.rgb, SkyTop.rgb, 0.5 + 0.5 * n.y) * (0.45 + 0.2 * n.y) * open * ao;
    // light thrown back up from sunny ground
    ambient += SunColor.rgb * 0.05 * open * ao * (1.0 - n.y * 0.5) * SunDir.w;
    vec3 warm = vec3(1.0, 0.52, 0.20) * pow(light.r, 2.6) * 2.7 * flicker * ao;
    vec3 toTorch = Torch.xyz - world;
    float td = length(toTorch);
    vec3 torch = vec3(1.0, 0.60, 0.28) * Torch.w * (0.35 + 0.65 * max(dot(n, toTorch / max(td, 0.01)), 0.0))
            * pow(max(1.0 - td / 9.0, 0.0), 2.0) * 1.9;
    vec3 color;

    if (kind == 2) {
        vec3 dir = normalize(world - CamPos.xyz);
        vec2 cell = floor(world.xz * 16.0) / 16.0;
        float t = CamPos.w;
        vec3 wave = normalize(vec3(
                (vnoise(cell * 0.9 + t * 0.5) - 0.5) * 0.34 + (vnoise(cell * 3.1 - t * 0.9) - 0.5) * 0.16, 1.0,
                (vnoise(cell * 0.8 - t * 0.4 + 40.0) - 0.5) * 0.34 + (vnoise(cell * 2.7 + t * 0.8) - 0.5) * 0.16));
        vec3 bounce = reflect(dir, wave);
        bounce.y = abs(bounce.y);
        float fresnel = min(0.03 + 0.85 * pow(1.0 - max(dot(-dir, wave), 0.0), 5.0), 0.34);
        vec3 deep = albedo * (SkyTop.rgb * 0.95 + SunColor.rgb * 0.30 * shade) * open;
        // the body of the water keeps its own blue under a warm sky
        deep += vec3(0.010, 0.060, 0.105) * open * (0.35 + dot(SkyLow.rgb + SkyTop.rgb, vec3(0.5))) * (0.75 + 0.25 * shade);
        float glint = pow(max(dot(bounce, SunDir.xyz), 0.0), 260.0) * 26.0 * shade;
        color = mix(deep, skyColor(bounce) * (0.35 + 0.65 * open), fresnel) + SunColor.rgb * glint;
        color += albedo * (warm + torch);
        color = withFog(color * modulate.rgb, world);
        fragColor = vec4(color, clamp(0.62 + fresnel, 0.0, 1.0) * modulate.a);
        return;
    }
    color = albedo * (SunColor.rgb * toSun * shade + ambient + warm + torch);
    if (kind == 1 && shade > 0.0) {
        // sun coming through leaves and grass
        float through = pow(max(dot(normalize(world - CamPos.xyz), SunDir.xyz), 0.0), 3.0);
        color += albedo * SunColor.rgb * through * shade * 0.9;
    }
    if (kind == 3) {
        color = albedo * (2.1 + 0.9 * flicker) + color * 0.3;
    }
    color = color * modulate.rgb + albedo * modulate.a;
    fragColor = vec4(withFog(color, world), 1.0);
}
