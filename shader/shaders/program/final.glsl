#include "/lib/common.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex0;
layout(location = 0) out vec4 outColor;
void main() {
    ivec2 px = ivec2(uv * viewSize());
    ivec2 lim = ivec2(viewSize()) - 1;
    vec3 c = texelFetch(colortex0, clamp(px, ivec2(0), lim), 0).rgb;
    // contrast-adaptive sharpening
    if (SHARPENING > 0.01) {
        vec3 n = texelFetch(colortex0, clamp(px + ivec2(0, 1), ivec2(0), lim), 0).rgb;
        vec3 s = texelFetch(colortex0, clamp(px - ivec2(0, 1), ivec2(0), lim), 0).rgb;
        vec3 e = texelFetch(colortex0, clamp(px + ivec2(1, 0), ivec2(0), lim), 0).rgb;
        vec3 w = texelFetch(colortex0, clamp(px - ivec2(1, 0), ivec2(0), lim), 0).rgb;
        vec3 mn = min(c, min(min(n, s), min(e, w)));
        vec3 mx = max(c, max(max(n, s), max(e, w)));
        vec3 amp = sqrt(saturate(min(mn, 1.0 - mx) / max(mx, vec3(1.0e-3))));
        vec3 k = -amp * 0.2 * SHARPENING;
        c = saturate((c + (n + s + e + w) * k) / (1.0 + 4.0 * k));
    }
    // hides banding in skies
    c += (blueNoise(px) - 0.5) / 255.0;
    outColor = vec4(c, 1.0);
}
#endif
