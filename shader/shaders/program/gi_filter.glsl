// Edge-aware blur of the bounce light, in two passes
#include "/lib/common.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex2;
#ifdef SECOND_PASS
uniform sampler2D colortex6;
#define SOURCE colortex6
#define TAPS 8
#else
uniform sampler2D colortex9;
#define SOURCE colortex9
#define TAPS 16
#endif
uniform sampler2D colortex14;
uniform sampler2D depthtex1;
/* RENDERTARGETS: 6 */
layout(location = 0) out vec4 outGI;
void main() {
    ivec2 c = ivec2(gl_FragCoord.xy);
    float z = texelFetch(depthtex1, c, 0).r;
    vec4 mid = texelFetch(SOURCE, c, 0);
#ifdef GI
    if (z < 1.0 && z > HAND_Z) {
        vec3 vp = screenToView(uv, z);
        vec3 n = decodeNormal(texelFetch(colortex2, c, 0).xy);
        vec3 nv = dirToView(n);
        vec4 sum = mid;
        float w = 1.0;
        // freshly revealed pixels have no history yet, so they borrow from farther away
        float age = texelFetch(colortex14, c, 0).r;
        float radius = mix(26.0, 9.0, saturate(age / 14.0)) * viewHeight / 1080.0 + 2.0;
#ifdef SECOND_PASS
        radius *= 0.45;
#endif
        float rot = ditherAt(gl_FragCoord.xy, 71) * TAU;
        ivec2 lim = ivec2(viewSize()) - 1;
        float planeK = 9.0 / (0.4 + 0.03 * length(vp));
        for (int i = 0; i < TAPS; i++) {
            ivec2 q = clamp(c + ivec2(round(vogel(i, TAPS, rot) * radius)), ivec2(0), lim);
            float qz = texelFetch(depthtex1, q, 0).r;
            if (qz >= 1.0 || qz < HAND_Z) continue;
            vec3 qp = screenToView((vec2(q) + 0.5) / viewSize(), qz);
            vec3 qn = decodeNormal(texelFetch(colortex2, q, 0).xy);
            float k = exp(-abs(dot(qp - vp, nv)) * planeK) * pow(saturate(dot(n, qn)), 12.0);
            sum += texelFetch(SOURCE, q, 0) * k;
            w += k;
        }
        mid = sum / w;
    }
#endif
    outGI = mid;
}
#endif
