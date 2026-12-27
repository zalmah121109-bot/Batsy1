// Reflections on wet, polished and metallic surfaces
#define SKY_SAMPLER
#define LIGHT_VARYINGS
#include "/lib/common.glsl"
#include "/lib/atmosphere.glsl"
#include "/lib/brdf.glsl"
#include "/lib/ssr.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform sampler2D colortex2;
uniform sampler2D colortex3;
uniform sampler2D colortex6;
uniform sampler2D colortex11;
uniform sampler2D depthtex1;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;
void main() {
    ivec2 px = ivec2(gl_FragCoord.xy);
    vec3 col = texelFetch(colortex0, px, 0).rgb;
    outColor = vec4(col, 1.0);
    float z = texelFetch(depthtex1, px, 0).r;
    if (z >= 1.0) return;
    vec4 g3 = texelFetch(colortex3, px, 0);
    float smoothness = g3.r;
    float metal = g3.g > 0.898 ? 1.0 : 0.0;
    if (smoothness < 0.30 && metal < 0.5) return;
    vec4 g1 = texelFetch(colortex1, px, 0);
    if (int((1.0 - g1.a) * 255.0 + 0.5) == 3) return;
    vec4 g2 = texelFetch(colortex2, px, 0);
    vec3 alb = toLinear(g1.rgb);
    vec3 N = decodeNormal(g2.xy);
    vec2 lm = unpack2x8(g2.z);
    vec3 vp = screenToView(uv, z);
    vec3 vd = normalize(vp);
    vec3 V = -dirToWorld(vd);
    float rough = roughnessOf(smoothness);
    vec3 F0 = specularF0(g3.g, alb);

    // pick a microfacet, TAA averages the picks
    float r1 = ditherAt(gl_FragCoord.xy, 101);
    float r2 = ditherAt(gl_FragCoord.yx + 9.0, 137) * 0.55;
    if (z < HAND_Z) r2 = 0.0;
    float ct = sqrt((1.0 - r2) / (1.0 + (rough * rough - 1.0) * r2));
    float st = sqrt(1.0 - ct * ct);
    vec3 H = basisFrom(N) * vec3(cos(r1 * TAU) * st, sin(r1 * TAU) * st, ct);
    vec3 R = reflect(-V, H);
    if (dot(R, N) < 0.0) R = reflect(-V, N);

    float ao = texelFetch(colortex6, px, 0).a;
#ifdef WORLD_OVERWORLD
    float open = smoothstep(0.35, 0.95, lm.y);
#else
    float open = 1.0;
#endif
    vec3 up = R.y > 0.0 ? skyRadiance(R) : mix(skyRadiance(normalize(vec3(R.x, 0.02, R.z))), ambDown, saturate(-R.y * 4.0));
    vec3 env = up * open * ao;
    env += blockLight(lm.x) * 0.20 + minimumLight();
#ifdef SSR
    if (smoothness > 0.42 && z > HAND_Z) {
        vec3 rv = dirToView(R);
        vec3 h = traceScreen(depthtex1, vp + dirToView(N) * (0.02 + 0.002 * length(vp)), rv, ditherAt(gl_FragCoord.xy, 151), SSR_STEPS);
        if (h.z > 0.5) {
            vec3 c = textureLod(colortex0, h.xy, 0.0).rgb;
            float cap = clamp(5.0 / max(texelFetch(colortex11, ivec2(0), 0).r, 0.05), 0.8, 30.0);
            c *= min(1.0, cap / max(luminance(c), 1.0e-3));
            env = mix(env, c, screenEdgeFade(h.xy) * smoothstep(0.42, 0.60, smoothness));
        }
    }
#endif
    float NoV = saturate(dot(N, V));
    vec3 k = envBRDF(F0, rough, NoV) * smoothstep(0.28, 0.50, max(smoothness, metal));
    outColor.rgb = finite(col * (1.0 - k * (1.0 - metal)) + env * k);
}
#endif
