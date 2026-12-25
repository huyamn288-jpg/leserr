#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) out vec4 fragColor;

void main() {
    float time = GameTime * 1200.0;
    vec2 center = texCoord - 0.5;
    float dist = length(center);
    vec2 dir = center / max(dist, 0.001);

    // heat ripples moving out from the middle
    float ripple = sin(dist * 55.0 - time * 28.0) * 0.006;
    vec2 wobble = vec2(sin(texCoord.y * 40.0 + time * 25.0), cos(texCoord.x * 40.0 + time * 22.0)) * 0.0022;
    vec2 uv = texCoord + dir * ripple + wobble;

    // zoom blur with color splitting
    vec3 color = vec3(0.0);
    for (int i = 0; i < 8; i++) {
        float s = float(i) / 8.0 * 0.05;
        color.r += texture(InSampler, uv - center * (s + 0.012)).r;
        color.g += texture(InSampler, uv - center * s).g;
        color.b += texture(InSampler, uv - center * (s - 0.012)).b;
    }
    color /= 8.0;

    // bloom around bright things such as the beam
    vec3 bloom = vec3(0.0);
    for (int i = 0; i < 12; i++) {
        float a = float(i) * 0.5236;
        vec2 offset = vec2(cos(a) * InSize.y / InSize.x, sin(a)) * 0.022;
        bloom += max(texture(InSampler, uv + offset).rgb - 0.65, 0.0);
    }
    color = clamp(color + bloom / 12.0 * 2.2, 0.0, 1.0);

    // contrast, cold blue grade, vignette
    color = mix(color, color * color * (3.0 - 2.0 * color), 0.5);
    color *= vec3(0.9, 1.02, 1.18);
    color *= 1.0 - smoothstep(0.35, 0.8, dist) * 0.55;

    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
