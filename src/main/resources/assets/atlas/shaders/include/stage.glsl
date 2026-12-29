#ifndef ATLAS_STAGE
#define ATLAS_STAGE

layout(std140) uniform AtlasStage {
    mat4 ViewProj;
    mat4 SunMat;
    vec4 CamPos;      // w: seconds
    vec4 CamRight;    // scaled to the edge of the picture, w: depth runs 0..1
    vec4 CamUp;
    vec4 CamForward;  // w: near plane
    vec4 SunDir;      // w: shadow strength
    vec4 SunColor;
    vec4 SkyTop;
    vec4 SkyLow;
    vec4 FogColor;    // w: density
    vec4 FogLayer;    // x: height, y: thickness, z: density, w: cloud height
    vec4 Torch;       // position, w: strength
    vec4 Build;       // centre xz, radius, w: picture height
    vec4 Post;        // focus distance, depth blur, whole blur, darkness
    vec4 SunScreen;   // xy, z: ray strength, w: exposure
};

float hash1(vec3 p) {
    p = fract(p * 0.3183099 + vec3(0.11, 0.17, 0.13));
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float hash2(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash2(i), hash2(i + vec2(1, 0)), f.x), mix(hash2(i + vec2(0, 1)), hash2(i + vec2(1, 1)), f.x), f.y);
}

vec3 skyColor(vec3 dir) {
    float up = max(dir.y, 0.0);
    vec3 c = mix(SkyLow.rgb, SkyTop.rgb, pow(up, 0.55));
    float toward = max(dot(dir, SunDir.xyz), 0.0);
    c += SunColor.rgb * (pow(toward, 6.0) * 0.10 + pow(toward, 48.0) * 0.22) * (1.0 - up * 0.5);
    return c;
}

vec3 withFog(vec3 color, vec3 pos) {
    vec3 ray = pos - CamPos.xyz;
    float dist = length(ray);
    vec3 dir = ray / max(dist, 0.001);
    float far = 1.0 - exp(-pow(dist * FogColor.w, 1.6));
    // a bank of mist with a flat top, thicker the longer the eye looks through it
    float inside = clamp((FogLayer.x - pos.y) / FogLayer.y, 0.0, 1.0);
    float bank = 1.0 - exp(-inside * FogLayer.z * min(dist, 90.0) * 0.05);
    float toward = pow(max(dot(dir, SunDir.xyz), 0.0), 8.0);
    vec3 fog = FogColor.rgb + SunColor.rgb * toward * 0.16;
    return mix(color, fog, 1.0 - (1.0 - far) * (1.0 - bank));
}

#endif
