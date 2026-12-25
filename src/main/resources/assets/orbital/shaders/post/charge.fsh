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

    // split the colors apart, pulsing
    vec2 shift = center * (0.012 + 0.008 * sin(time * 12.0));
    vec3 color = vec3(texture(InSampler, texCoord + shift).r,
                      texture(InSampler, texCoord).g,
                      texture(InSampler, texCoord - shift).b);

    // darken, drain color, red warning edges and scan lines
    float luma = dot(color, vec3(0.3, 0.59, 0.11));
    color = mix(color, vec3(luma) * vec3(1.05, 0.75, 0.75), 0.55);
    color *= 1.0 - smoothstep(0.25, 0.75, dist) * 0.7;
    color.r += smoothstep(0.3, 0.75, dist) * (0.18 + 0.12 * sin(time * 9.0));
    color -= sin(texCoord.y * OutSize.y * 1.5 + time * 20.0) * 0.025;

    fragColor = vec4(color, 1.0);
}
