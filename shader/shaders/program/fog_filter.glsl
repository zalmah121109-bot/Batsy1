// Cleans the light shafts: depth-aware blur, then accumulation over past frames
#include "/lib/common.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex4;
uniform sampler2D colortex12;
uniform sampler2D depthtex0;
uniform sampler2D depthtex1;
uniform sampler2D colortex8;
uniform sampler2D colortex13;
#include "/lib/airdepth.glsl"
/* RENDERTARGETS: 4,12 */
layout(location = 0) out vec4 outFog;
layout(location = 1) out vec4 outHistory;

float viewDist(vec2 p, float z) { return z >= 1.0 ? far * 4.0 : -screenToView(p, z).z; }

void main() {
    vec2 px = 1.0 / floor(viewSize() * 0.5);
    float z = airDepth(uv);
    float l = viewDist(uv, z);
    vec4 sum = vec4(0.0);
    float w = 0.0;
    vec4 m1 = vec4(0.0);
    vec4 m2 = vec4(0.0);
    for (int y = -2; y <= 2; y++) {
        for (int x = -2; x <= 2; x++) {
            // spread by 1.5 texels: linear filtering covers the gaps
            vec2 q = clamp(uv + vec2(x, y) * 1.5 * px, px * 0.5, 1.0 - px * 0.5);
            vec4 c = textureLod(colortex4, q, 0.0);
            c.rgb = c.rgb / (1.0 + luminance(c.rgb)); // one bright speck must not win
            float lq = viewDist(q, airDepth(q));
            float k = exp(-float(x * x + y * y) * 0.22) * (0.02 + exp(-abs(lq - l) / (0.6 + l * 0.12)));
            sum += c * k;
            w += k;
            m1 += c;
            m2 += c * c;
        }
    }
    vec4 cur = sum / w;
    m1 /= 25.0;
    vec4 sd = sqrt(max(m2 / 25.0 - m1 * m1, vec4(0.0)));
#ifdef TAA
    // shafts hang in the air, so they are tracked at a middle distance along the ray
    vec3 eye = eyeOffset();
    vec3 dir = normalize(viewToPlayer(screenToView(uv, max(z, HAND_Z + 0.001))) - eye);
    vec3 p = reproject(eye + dir * min(l, 24.0), false);
    if (onScreen(p.xy)) {
        vec4 old = textureLod(colortex12, p.xy, 0.0);
        if (!any(isnan(old)) && old.a > 0.0) {
            vec4 slack = sd * 1.6 + abs(cur) * 0.06 + 0.002;
            old = clamp(old, min(m1, cur) - slack, max(m1, cur) + slack);
            cur = mix(old, cur, 0.08);
        }
    }
#endif
    outHistory = cur;
    cur.rgb /= max(1.0 - luminance(cur.rgb), 1.0e-3);
    outFog = vec4(finite(cur.rgb), saturate(cur.a));
}
#endif
