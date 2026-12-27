// Bloom, exposure and tone mapping
#include "/lib/common.glsl"
#include "/lib/bloom.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex0;
uniform sampler2D colortex6;
uniform sampler2D colortex11;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

vec3 bicubic(sampler2D s, vec2 p, vec4 tile) {
    vec2 sz = viewSize();
    vec2 x = p * sz - 0.5;
    vec2 f = fract(x);
    vec2 b = x - f + 0.5;
    vec2 f2 = f * f;
    vec2 f3 = f2 * f;
    vec2 w0 = (1.0 - 3.0 * f + 3.0 * f2 - f3) / 6.0;
    vec2 w1 = (4.0 - 6.0 * f2 + 3.0 * f3) / 6.0;
    vec2 w3 = f3 / 6.0;
    vec2 w2 = 1.0 - w0 - w1 - w3;
    vec2 g0 = w0 + w1;
    vec2 g1 = w2 + w3;
    vec2 p0 = (b + w1 / g0 - 1.0) / sz;
    vec2 p1 = (b + w3 / g1 + 1.0) / sz;
    return (textureLod(s, vec2(p0.x, p0.y), 0.0).rgb * g0.x + textureLod(s, vec2(p1.x, p0.y), 0.0).rgb * g1.x) * g0.y
         + (textureLod(s, vec2(p0.x, p1.y), 0.0).rgb * g0.x + textureLod(s, vec2(p1.x, p1.y), 0.0).rgb * g1.x) * g1.y;
}

// filmic curve in a wide working space (ACES RRT/ODT fit)
vec3 tonemapACES(vec3 c) {
    const mat3 A = mat3(0.59719, 0.07600, 0.02840, 0.35458, 0.90834, 0.13383, 0.04823, 0.01566, 0.83777);
    const mat3 B = mat3(1.60475, -0.10208, -0.00327, -0.53108, 1.10813, -0.07276, -0.07367, -0.00605, 1.07602);
    vec3 v = A * c;
    vec3 a = v * (v + 0.0245786) - 0.000090537;
    vec3 b = v * (0.983729 * v + 0.4329510) + 0.238081;
    return saturate(B * (a / b));
}
// softer curve that keeps bright colours from shifting hue (AgX approximation)
vec3 tonemapAgX(vec3 c) {
    const mat3 A = mat3(0.842479, 0.0423282, 0.0423757, 0.0784336, 0.878469, 0.0784336, 0.0792237, 0.0791661, 0.879143);
    const mat3 B = mat3(1.196879, -0.0528969, -0.0529716, -0.0980209, 1.151903, -0.0980435, -0.0990297, -0.0989612, 1.151074);
    vec3 x = saturate((log2(max(A * c, vec3(1.0e-10))) + 12.47393) / 16.5);
    vec3 x2 = x * x;
    vec3 x4 = x2 * x2;
    x = 15.5 * x4 * x2 - 40.14 * x4 * x + 31.96 * x4 - 6.868 * x2 * x + 0.4298 * x2 + 0.1191 * x - 0.00232;
    float l = luminance(x);
    x = l + 1.25 * (pow(max(x, vec3(0.0)), vec3(1.12)) - l);
    return pow(saturate(B * x), vec3(2.2));
}

void main() {
    vec3 col = texelFetch(colortex0, ivec2(gl_FragCoord.xy), 0).rgb;
#ifdef BLOOM
    vec3 b = vec3(0.0);
    float w = 0.0;
    for (int i = 1; i <= BLOOM_LEVELS; i++) {
        vec4 t = bloomTile(i);
        float k = pow(float(i), -0.35);
        b += bicubic(colortex6, t.xy + uv * t.zw, t) * k;
        w += k;
    }
    float amt = 0.075 * BLOOM_STRENGTH * (1.0 + 0.8 * rainStrength + (isEyeInWater == 1 ? 1.5 : 0.0));
    col = mix(col, b / w, saturate(amt));
#endif
    float ex = texelFetch(colortex11, ivec2(0), 0).r;
    col *= ex * EXPOSURE;
#ifdef VIGNETTE
    vec2 q = uv - 0.5;
    col *= 1.0 - 0.38 * smoothstep(0.12, 0.62, dot(q, q) * 1.35);
#endif
    // eyes lose colour in the dark
    float l = luminance(col);
    float night = 1.0 - smoothstep(0.0, 0.055, l);
    col = mix(col, l * vec3(0.80, 0.95, 1.30), night * 0.35);
#if TONEMAP == 0
    col = tonemapACES(col * 1.15);
#else
    col = tonemapAgX(col);
#endif
    col = pow(col, vec3(1.0 / 2.2));
    col = mix(vec3(luminance(col)), col, SATURATION * 1.04);
    col = (col - 0.5) * CONTRAST + 0.5;
    outColor = vec4(saturate(col), 1.0);
}
#endif
