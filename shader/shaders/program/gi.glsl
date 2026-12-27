// Bounce light (rgb) and ambient occlusion (a), accumulated over time
#include "/lib/common.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex2;
uniform sampler2D colortex5;
uniform sampler2D colortex9;
uniform sampler2D colortex11;
uniform sampler2D colortex14;
uniform sampler2D depthtex1;
/* RENDERTARGETS: 9,14 */
layout(location = 0) out vec4 outGI;
layout(location = 1) out vec4 outAge;

void main() {
    outAge = vec4(0.0);
    float z = texelFetch(depthtex1, ivec2(gl_FragCoord.xy), 0).r;
    if (z >= 1.0 || z < HAND_Z) { outGI = vec4(0.0, 0.0, 0.0, 1.0); return; }
#ifndef GI
    outGI = vec4(0.0, 0.0, 0.0, 1.0);
#else
    vec3 vp = screenToView(uv, z);
    vec3 n = dirToView(decodeNormal(texelFetch(colortex2, ivec2(gl_FragCoord.xy), 0).xy));
    mat3 basis = basisFrom(n);
    vec3 pp = viewToPlayer(vp);
    float dist = length(vp);
    bool hand = z < HAND_Z;
    vec3 prevUV = hand ? vec3(uv, dist) : reproject(pp, false);

    // a tiny bright emitter (torch flame, spider eyes) may not blow up single pixels
    float ex = texelFetch(colortex11, ivec2(0), 0).r;
    float cap = clamp(1.6 / max(ex, 0.05), 0.2, 9.0);
    vec3 sum = vec3(0.0);
    float occ = 0.0;
    vec3 origin = vp + n * (0.015 + dist * 0.0025);
    float reach = 5.0 + dist * 0.05;
    for (int r = 0; r < GI_RAYS; r++) {
        float r1 = ditherAt(gl_FragCoord.xy, 11 + r * 3);
        float r2 = ditherAt(gl_FragCoord.yx + 17.0, 29 + r * 5);
        float r3 = ditherAt(gl_FragCoord.xy + 41.0, 53 + r * 7);
        float ph = r1 * TAU;
        float s = sqrt(r2);
        vec3 dir = basis * vec3(cos(ph) * s, sin(ph) * s, sqrt(1.0 - r2));
        for (int i = 0; i < GI_STEPS; i++) {
            float x = (float(i) + 0.15 + 0.85 * r3) / float(GI_STEPS);
            float t = reach * x * x + 0.03;
            vec3 q = origin + dir * t;
            if (q.z > -near) break;
            vec3 sp = viewToScreen(q);
            if (!onScreen(sp.xy)) break;
            float dz = textureLod(depthtex1, sp.xy, 0.0).r;
            if (dz < HAND_Z || dz >= 1.0) continue;
            float scene = -screenToView(sp.xy, dz).z;
            float diff = -q.z - scene;
            if (diff > 0.0 && diff < 0.35 + t * 0.9) {
                occ += 1.0 - smoothstep(0.35, 1.0, t / reach);
                vec3 rp = reproject(viewToPlayer(screenToView(sp.xy, dz)), false);
                if (onScreen(rp.xy)) {
                    vec3 c = textureLod(colortex5, rp.xy, 0.0).rgb;
                    float l = luminance(c);
                    sum += c * min(1.0, cap / max(l, 1.0e-4));
                }
                break;
            }
        }
    }
    vec4 cur = vec4(sum, 0.0) / float(GI_RAYS);
    cur.a = 1.0 - occ / float(GI_RAYS);
    cur.rgb = finite(cur.rgb);

    float age = 0.0;
    if (onScreen(prevUV.xy)) {
        vec4 old = textureLod(colortex9, prevUV.xy, 0.0);
        float oldDist = textureLod(colortex5, prevUV.xy, 0.0).a;
        bool ok = abs(oldDist - prevUV.z) < 0.06 * prevUV.z + 0.12;
        if (ok && !any(isnan(old))) {
            age = min(textureLod(colortex14, prevUV.xy, 0.0).r + 1.0, 28.0);
            cur = mix(old, cur, 1.0 / (age + 1.0));
        }
    }
    outGI = cur;
    outAge = vec4(age);
#endif
}
#endif
