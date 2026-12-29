#version 330
#extension GL_ARB_separate_shader_objects : require

#include <atlas:stage.glsl>

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;
layout(location = 3) in vec4 Light;

layout(location = 0) out vec2 uv;
layout(location = 1) out vec4 tint;
layout(location = 2) out vec4 light;
layout(location = 3) out vec3 world;
layout(location = 4) out vec3 normal;
layout(location = 5) out vec4 modulate;

const vec3 NORMALS[8] = vec3[8](vec3(0, 1, 0), vec3(0, -1, 0), vec3(0, 0, -1), vec3(0, 0, 1), vec3(-1, 0, 0),
        vec3(1, 0, 0), vec3(0, 1, 0), vec3(0, 1, 0));

float outBack(float t) {
    float u = t - 1.0;
    return 1.0 + 2.4 * u * u * u + 1.4 * u * u;
}

void main() {
    int flags = int(Light.a * 255.0 + 0.5);
    int kind = flags >> 6;
    vec3 corner = vec3(float((flags >> 3) & 1), float((flags >> 4) & 1), float((flags >> 5) & 1));
    vec3 centre = Position - corner + 0.5;
    vec3 p = Position;
    vec3 n = NORMALS[flags & 7];

    // blocks arrive one after another: from below for the land, out of the air for everything that moves
    float order = hash1(floor(centre) + 0.5);
    if (ModelOffset.y > 0.5) {
        float d = distance(centre.xz, Build.xy);
        float t = clamp((Build.z - d - order * 9.0) / 9.0, 0.0, 1.0);
        if (t < 1.0) {
            p = centre + (p - centre) * t;
            p.y -= (1.0 - t) * (1.0 - t) * 16.0;
        }
    } else if (ModelOffset.x < 1.0) {
        float t = clamp(ModelOffset.x * 1.7 - order * 0.7, 0.0, 1.0);
        float e = outBack(t);
        p = centre + (p - centre) * e;
        float away = 1.0 - t;
        p += vec3(cos(order * 40.0), 1.4, sin(order * 40.0)) * away * away * (3.0 + order * 6.0);
    }
    vec3 w = (ModelViewMat * vec4(p, 1.0)).xyz;
    n = mat3(ModelViewMat) * n;
    float time = CamPos.w;
    if (kind == 1) {
        float sway = Color.a > 0.5 ? corner.y * 0.13 : 0.035;
        w.x += sin(time * 1.7 + w.x * 0.6 + w.z * 0.4) * sway;
        w.z += cos(time * 1.3 + w.x * 0.3 + w.z * 0.7) * sway * 0.7;
    } else if (kind == 2) {
        w.y += sin(time * 1.4 + w.x * 0.7) * 0.035 + cos(time * 1.1 + w.z * 0.6) * 0.035;
    }
#ifdef SHADOW
    gl_Position = SunMat * vec4(w, 1.0);
#else
    gl_Position = ViewProj * vec4(w - CamPos.xyz, 1.0);
#endif
    uv = UV0;
    tint = vec4(Color.rgb, Color.a);
    light = vec4(Light.rgb, float(kind));
    world = w;
    normal = normalize(n);
    modulate = ColorModulator;
}
