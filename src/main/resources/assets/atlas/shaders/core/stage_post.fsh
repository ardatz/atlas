#version 330
#extension GL_ARB_separate_shader_objects : require

#include <atlas:stage.glsl>

uniform sampler2D Sampler0;
#ifdef COMPOSITE
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
#endif

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

vec3 box(vec2 at, float r) {
    vec2 t = r / vec2(textureSize(Sampler0, 0));
    return (texture(Sampler0, at + vec2(-t.x, -t.y)).rgb + texture(Sampler0, at + vec2(t.x, -t.y)).rgb
            + texture(Sampler0, at + vec2(-t.x, t.y)).rgb + texture(Sampler0, at + vec2(t.x, t.y)).rgb) * 0.25;
}

#ifdef COMPOSITE
vec3 film(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

float distanceAt(vec2 at) {
    float z = texture(Sampler2, at).r;
    if (CamRight.w < 0.5) {
        z = z * 2.0 - 1.0;
        z = z * 0.5 + 0.5;
    }
    return z <= 0.00001 ? 4000.0 : CamForward.w / z;
}

float blurAt(float dist) {
    return clamp(abs(1.0 - Post.x / dist) * Post.y, 0.0, 1.0);
}
#endif

void main() {
#ifdef PREFILTER
    vec3 c = box(texCoord, 1.0);
    float bright = max(c.r, max(c.g, c.b));
    c *= max(bright - 0.85, 0.0) / max(bright, 0.001);
    fragColor = vec4(min(c, vec3(24.0)), 1.0);
#endif
#ifdef DOWN
    fragColor = vec4(texture(Sampler0, texCoord).rgb * 0.3 + box(texCoord, 1.6) * 0.7, 1.0);
#endif
#ifdef UP
    fragColor = vec4((box(texCoord, 1.0) * 0.6 + box(texCoord, 2.0) * 0.4) * 0.75, 1.0);
#endif
#ifdef COMPOSITE
    vec2 texel = 1.0 / vec2(textureSize(Sampler0, 0));
    float aspect = texel.y / texel.x;
    float here = distanceAt(texCoord);
    float amount = max(blurAt(here), Post.z);
    vec3 color = texture(Sampler0, texCoord).rgb;
    float noise = hash2(gl_FragCoord.xy + fract(CamPos.w) * 61.0);
#ifdef TAPS
    if (amount > 0.03) {
        float radius = amount * 0.013;
        float turn = noise * 6.283;
        vec3 sum = color;
        float weight = 1.0;
        for (int i = 0; i < TAPS; i++) {
            float r = sqrt((float(i) + 0.5) / float(TAPS)) * radius;
            float a = float(i) * 2.39996 + turn;
            vec2 at = texCoord + vec2(cos(a) / aspect, sin(a)) * r;
            float w = max(max(blurAt(distanceAt(at)), Post.z), 0.02);
            vec3 s = texture(Sampler0, at).rgb;
            sum += min(s, vec3(12.0)) * w;
            weight += w;
        }
        color = sum / weight;
    }
#endif
    color += texture(Sampler1, texCoord).rgb * 0.16;
#ifdef RAYS
    if (SunScreen.z > 0.001) {
        vec2 step1 = (SunScreen.xy - texCoord) / float(RAYS) * 0.85;
        vec2 at = texCoord + step1 * noise;
        float ray = 0.0;
        float fall = 1.0;
        for (int i = 0; i < RAYS; i++) {
            ray += texture(Sampler2, at).r <= 0.00001 ? fall : 0.0;
            fall *= 0.94;
            at += step1;
        }
        vec2 off = (texCoord - SunScreen.xy) * vec2(aspect, 1.0);
        color += SunColor.rgb * ray / float(RAYS) * SunScreen.z * exp(-dot(off, off) * 1.6) * 0.55;
    }
#endif
    color *= SunScreen.w * (1.0 - Post.w);
    color = film(color);
    color = pow(color, vec3(1.0 / 2.2));
    // slightly richer shadows and a soft dark frame
    color = mix(vec3(dot(color, vec3(0.3, 0.6, 0.1))), color, 1.10);
    vec2 v = texCoord - 0.5;
    color *= 1.0 - dot(v, v) * 0.62;
    color += (noise - 0.5) / 200.0;
    fragColor = vec4(color, 1.0);
#endif
}
