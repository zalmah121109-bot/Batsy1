// Optional camera effects: depth of field and motion blur
#include "/lib/common.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex0;
uniform sampler2D depthtex0;
uniform float centerDepthSmooth;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;
float coc(float d, float f) { return clamp((d - f) / max(d, 0.1) * 1.4 / (1.0 + f * 0.12), -1.0, 1.0); }
void main() {
    vec3 col = textureLod(colortex0, uv, 0.0).rgb;
    float z = textureLod(depthtex0, uv, 0.0).r;
    float dither = ditherAt(gl_FragCoord.xy, 211);
#ifdef MOTION_BLUR
    if (z > HAND_Z) {
        vec3 pp = viewToPlayer(screenToView(uv, z));
        vec2 v = (uv - reproject(pp, z >= 1.0).xy) * MOTION_BLUR_STRENGTH;
        v *= min(1.0, 0.05 / max(length(v), 1.0e-5));
        vec3 s = vec3(0.0);
        for (int i = 0; i < 8; i++) s += textureLod(colortex0, clamp(uv + v * ((float(i) + dither) / 8.0 - 0.5), vec2(0.001), vec2(0.999)), 0.0).rgb;
        col = s / 8.0;
    }
#endif
#ifdef DOF
    if (z > HAND_Z) {
        float f = -screenToView(vec2(0.5), max(centerDepthSmooth, HAND_Z + 0.01)).z;
        float c = coc(-screenToView(uv, z).z, f);
        float r = abs(c) * viewHeight * 0.013 * DOF_STRENGTH;
        if (r > 0.6) {
            vec3 s = col;
            float w = 1.0;
            for (int i = 0; i < 36; i++) {
                vec2 o = vogel(i, 36, dither * 0.6) * r;
                vec2 q = uv + o / viewSize();
                float cq = coc(-screenToView(q, textureLod(depthtex0, q, 0.0).r).z, f);
                float k = cq < c ? smoothstep(0.0, 1.0, abs(cq) * viewHeight * 0.013 * DOF_STRENGTH / max(length(o), 0.5)) : 1.0;
                vec3 t = textureLod(colortex0, q, 0.0).rgb;
                k *= 1.0 + min(luminance(t), 8.0) * 0.35;
                s += t * k;
                w += k;
            }
            col = s / w;
        }
    }
#endif
    outColor = vec4(finite(col), 1.0);
}
#endif
