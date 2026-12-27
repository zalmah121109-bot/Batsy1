// Temporal anti-aliasing with variance clipping. Alpha of the history stores view distance
#include "/lib/common.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex0;
uniform sampler2D colortex5;
uniform sampler2D depthtex0;
uniform sampler2D depthtex1;
/* RENDERTARGETS: 0,5 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outHistory;

vec3 toYCoCg(vec3 c) { return vec3(0.25 * c.r + 0.5 * c.g + 0.25 * c.b, 0.5 * c.r - 0.5 * c.b, -0.25 * c.r + 0.5 * c.g - 0.25 * c.b); }
vec3 fromYCoCg(vec3 c) { float t = c.x - c.z; return vec3(t + c.y, c.x + c.z, t - c.y); }
vec3 squash(vec3 c) { return c / (1.0 + max(c.r, max(c.g, c.b))); }
vec3 unsquash(vec3 c) { return c / max(1.0 - max(c.r, max(c.g, c.b)), 1.0e-3); }

vec3 historyBicubic(vec2 p) {
    vec2 sz = viewSize();
    vec2 s = p * sz;
    vec2 c = floor(s - 0.5) + 0.5;
    vec2 f = s - c;
    vec2 w0 = f * (-0.5 + f * (1.0 - 0.5 * f));
    vec2 w1 = 1.0 + f * f * (-2.5 + 1.5 * f);
    vec2 w2 = f * (0.5 + f * (2.0 - 1.5 * f));
    vec2 w3 = f * f * (-0.5 + 0.5 * f);
    vec2 w12 = w1 + w2;
    vec2 t0 = (c - 1.0) / sz;
    vec2 t3 = (c + 2.0) / sz;
    vec2 t12 = (c + w2 / w12) / sz;
    vec4 r = vec4(textureLod(colortex5, vec2(t12.x, t0.y), 0.0).rgb, 1.0) * w12.x * w0.y;
    r += vec4(textureLod(colortex5, vec2(t0.x, t12.y), 0.0).rgb, 1.0) * w0.x * w12.y;
    r += vec4(textureLod(colortex5, t12, 0.0).rgb, 1.0) * w12.x * w12.y;
    r += vec4(textureLod(colortex5, vec2(t3.x, t12.y), 0.0).rgb, 1.0) * w3.x * w12.y;
    r += vec4(textureLod(colortex5, vec2(t12.x, t3.y), 0.0).rgb, 1.0) * w12.x * w3.y;
    return max(r.rgb / r.a, vec3(0.0));
}

void main() {
    ivec2 px = ivec2(gl_FragCoord.xy);
    ivec2 lim = ivec2(viewSize()) - 1;
    vec3 raw = finite(texelFetch(colortex0, px, 0).rgb);
    float zs = texelFetch(depthtex1, px, 0).r;
    float solidDist = length(screenToView(uv, zs));
#ifndef TAA
    outColor = vec4(raw, 1.0);
    outHistory = vec4(raw, solidDist);
#else
    float zc = texelFetch(depthtex0, px, 0).r;
    if (zc < HAND_Z) { // a sword swing must not drag its past frames along
        outColor = vec4(raw, 1.0);
        outHistory = vec4(raw, solidDist);
        return;
    }
    vec3 cur = toYCoCg(squash(raw));
    float cnt = 0.0;
    vec3 m1 = vec3(0.0);
    vec3 m2 = vec3(0.0);
    vec3 mn = vec3(1.0e9);
    vec3 mx = vec3(-1.0e9);
    float zn = 1.0;
    ivec2 zp = px;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            ivec2 q = clamp(px + ivec2(x, y), ivec2(0), lim);
            float z = texelFetch(depthtex0, q, 0).r;
            if (z < HAND_Z) continue;
            cnt += 1.0;
            vec3 c = toYCoCg(squash(finite(texelFetch(colortex0, q, 0).rgb)));
            m1 += c; m2 += c * c;
            mn = min(mn, c); mx = max(mx, c);
            if (z < zn) { zn = z; zp = q; }
        }
    }
    m1 /= cnt;
    vec3 sd = sqrt(max(m2 / cnt - m1 * m1, vec3(0.0)));

    vec2 prev = uv;
    if (zn > HAND_Z) {
        vec2 q = (vec2(zp) + 0.5) / viewSize();
        vec3 pp = viewToPlayer(screenToView(q, zn));
        if (zn >= 1.0) pp = normalize(pp - eyeOffset()) * 1000.0;
        // current position without jitter
        vec2 now = projDiv(gbufferProjection, playerToView(pp)).xy * 0.5 + 0.5;
        prev = uv - (now - reproject(pp, zn >= 1.0).xy);
    }
    vec3 res = cur;
    if (onScreen(prev)) {
        vec3 h = toYCoCg(squash(finite(historyBicubic(prev))));
        vec3 lo = max(mn, m1 - sd * 1.35);
        vec3 hi = min(mx, m1 + sd * 1.35);
        // clip toward the neighbourhood centre
        vec3 c = 0.5 * (lo + hi);
        vec3 e = 0.5 * (hi - lo) + 1.0e-5;
        vec3 v = h - c;
        vec3 a = abs(v / e);
        float k = max(a.x, max(a.y, a.z));
        if (k > 1.0) h = c + v / k;
        float move = length((prev - uv) * viewSize());
        float w = mix(0.065, 0.16, saturate(move * 0.08));
        res = mix(h, cur, w);
    }
    vec3 o = unsquash(max(fromYCoCg(res), vec3(0.0)));
    outColor = vec4(o, 1.0);
    outHistory = vec4(o, solidDist);
#endif
}
#endif
