// Main lighting of opaque surfaces, plus the sky
#define SKY_SAMPLER
#define SHADOW_SAMPLER
#define LIGHT_VARYINGS
#include "/lib/common.glsl"
#include "/lib/atmosphere.glsl"
#include "/lib/clouds.glsl"
#include "/lib/brdf.glsl"
#include "/lib/shadows.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex1;
uniform sampler2D colortex2;
uniform sampler2D colortex3;
uniform sampler2D colortex6;
uniform sampler2D colortex10;
uniform sampler2D depthtex0;
uniform sampler2D depthtex1;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

#ifdef WORLD_OVERWORLD
vec3 stars(vec3 d) {
    // rotate with the sky
    vec3 a = sunDirW;
    vec3 u = normalize(cross(a, vec3(0.0, 0.57, 0.82)));
    vec3 q = vec3(dot(d, a), dot(d, u), dot(d, cross(a, u)));
    vec3 col = vec3(0.0);
    for (int k = 0; k < 2; k++) {
        float s = k == 0 ? 95.0 : 190.0;
        vec3 g = q * s;
        vec3 c = floor(g);
        float h = hash13(c + float(k) * 91.0);
        if (h > 0.988) {
            vec3 o = vec3(hash13(c + 3.1), hash13(c + 7.7), hash13(c + 13.3)) * 0.6 + 0.2;
            float r = length(cross(normalize(c + o), q)) * viewHeight * 0.55;
            float mag = pow((h - 0.988) / 0.012, 5.0) * 0.9 + 0.05;
            float tw = 0.75 + 0.25 * sin(frameTimeCounter * (2.0 + h * 40.0) + h * 900.0);
            col += mix(vec3(1.0, 0.72, 0.5), vec3(0.62, 0.78, 1.0), hash13(c + 21.0)) * exp(-r * r * 0.9) * mag * tw;
        }
    }
    // milky way
    float band = exp(-sqr(q.y * 1.1 + q.z * 0.8) * 9.0);
    float n = noise3D(q * 4.0) * 0.5 + noise3D(q * 11.0) * 0.3 + noise3D(q * 27.0) * 0.2;
    col += vec3(0.60, 0.68, 0.95) * band * smoothstep(0.32, 0.85, n) * 0.012;
    return col * 0.55 * NIGHT_BRIGHTNESS;
}
// Shooting stars: only a picture on the sky, nothing ever lands
vec3 meteors(vec3 d) {
    vec3 col = vec3(0.0);
#if METEORS > 0
    for (int k = 0; k < METEORS + 1; k++) {
        float period = (k == 0 ? 11.0 : 7.0) / float(METEORS);
        float clock = frameTimeCounter / period + float(k) * 0.37;
        float cell = floor(clock);
        vec3 r = vec3(hash13(vec3(cell, float(k), 1.7)), hash13(vec3(cell, float(k), 5.3)), hash13(vec3(cell, float(k), 9.1)));
        float life = 0.7 + r.z * 0.7;
        float x = (clock - cell) * period / life;
        if (x > 1.0) continue;
        float az = r.x * TAU;
        float el = 0.45 + r.y * 0.85;
        vec3 s = vec3(cos(az) * cos(el), sin(el), sin(az) * cos(el));
        vec3 v = normalize(cross(s, normalize(vec3(r.y - 0.5, r.z * 0.6 + 0.2, r.x - 0.5))));
        v.y = -abs(v.y);
        vec3 head = normalize(s + v * x * 0.55);
        vec3 dirT = normalize(v - head * dot(v, head));
        vec3 q = d - head;
        float along = -dot(q, dirT);
        float side = length(q + dirT * along);
        float len = 0.16 * smoothstep(0.0, 0.25, x);
        float tail = step(0.0, along) * saturate(1.0 - along / max(len, 1.0e-3));
        float w = 0.0011 + 1.2 / viewHeight * 0.6;
        float core = exp(-sqr(side / (w * (0.35 + 0.65 * tail)))) * tail * tail;
        core += exp(-dot(q, q) / sqr(w * 2.2)) * 1.5;
        col += mix(vec3(0.45, 0.75, 1.0), vec3(1.0, 0.92, 0.75), tail) * core * sin(PI * x) * (0.5 + r.z);
    }
#endif
    return col * 0.55 * NIGHT_BRIGHTNESS;
}
vec3 celestial(vec3 d) {
    vec3 T = lightTransmittance(vec3(0.0, PLANET_R + 400.0, 0.0), d);
    vec3 c = sunDirW.y < 0.05 ? (stars(d) + meteors(d)) * T * smoothstep(0.05, -0.16, sunDirW.y) : vec3(0.0);
    // sun with limb darkening
    float s = length(d - sunDirW) / 0.022;
    if (dot(d, sunDirW) > 0.0 && s < 1.15) {
        float mu = sqrt(max(0.0, 1.0 - s * s));
        c += SUN_E * 34.0 * T * (1.0 - smoothstep(0.92, 1.0, s)) * (0.45 + 0.55 * mu);
    }
    // moon: a lit sphere with craters and the current phase
    vec3 md = -sunDirW;
    vec3 mr = normalize(cross(md, vec3(0.0, 0.57, 0.82)));
    vec3 mu3 = cross(mr, md);
    vec2 m = vec2(dot(d, mr), dot(d, mu3)) / 0.048;
    float r2 = dot(m, m);
    if (dot(d, md) > 0.0 && r2 < 1.0) {
        vec3 n = vec3(m, sqrt(1.0 - r2));
        float ph = float(moonPhase) / 8.0 * TAU;
        vec3 l = vec3(sin(ph), 0.12, cos(ph));
        float lit = smoothstep(-0.03, 0.22, dot(n, normalize(l)));
        float maria = noise3D(n * 2.3 + 11.0) * 0.6 + noise3D(n * 5.0) * 0.4;
        float crater = noise3D(n * 14.0);
        float alb = mix(0.42, 1.0, smoothstep(0.34, 0.62, maria)) * (0.82 + 0.30 * crater);
        float edge = 1.0 - smoothstep(0.94, 1.0, r2);
        c = mix(c, vec3(0.92, 0.95, 1.0) * T * alb * (lit * 0.85 + 0.010) * 1.3, edge);
    }
    return c * (1.0 - rainStrength);
}
#endif

// short march toward the light through the depth buffer
float contactShadow(vec3 vp, vec3 n, float dither) {
#ifdef CONTACT_SHADOWS
    float dist = length(vp);
    if (dist > 48.0) return 1.0;
    vec3 l = dirToView(lightDirW);
    vec3 o = vp + n * (0.004 + dist * 0.0016);
    float len = 0.28 + dist * 0.012;
    for (int i = 0; i < 9; i++) {
        vec3 q = o + l * len * (float(i) + dither) / 9.0;
        if (q.z > -near) break;
        vec3 s = viewToScreen(q);
        if (!onScreen(s.xy)) break;
        float z = textureLod(depthtex1, s.xy, 0.0).r;
        if (z < HAND_Z) continue;
        float d = -q.z + screenToView(s.xy, z).z;
        if (d > 0.006 + dist * 0.0022 && d < 0.22 + dist * 0.01) return smoothstep(24.0, 48.0, dist);
    }
#endif
    return 1.0;
}

void main() {
    ivec2 px = ivec2(gl_FragCoord.xy);
    float z = texelFetch(depthtex1, px, 0).r;
    vec3 vp = screenToView(uv, z);
    vec3 pp = viewToPlayer(vp);
    vec3 dir = normalize(pp - eyeOffset());

    if (z >= 1.0) {
        vec3 sky = skyRadiance(dir);
#ifdef WORLD_OVERWORLD
        sky += celestial(dir);
        vec4 cl = textureLod(colortex10, uv, 0.0);
        cl.a = min(cl.a, 1.0);
        sky = sky * cl.a + cl.rgb;
#elif defined WORLD_END
        vec3 g = dir * 130.0;
        float h = hash13(floor(g));
        sky += vec3(0.75, 0.65, 1.0) * step(0.9965, h) * exp(-dot(fract(g) - 0.5, fract(g) - 0.5) * 22.0) * 0.8;
#endif
        outColor = vec4(finite(sky), 1.0);
        return;
    }

    vec4 g1 = texelFetch(colortex1, px, 0);
    vec4 g2 = texelFetch(colortex2, px, 0);
    vec4 g3 = texelFetch(colortex3, px, 0);
    vec3 alb = toLinear(g1.rgb);
    int id = int((1.0 - g1.a) * 255.0 + 0.5);
    vec3 N = decodeNormal(g2.xy);
    vec2 lm = unpack2x8(g2.z);
    vec3 geoN = decodeNormal(unpack2x8(g2.w));
    float smoothness = g3.r;
    float f0 = g3.g;
    float emission = g3.b;
    float sss = g3.a;
    vec3 V = -dir;
    float metal = f0 > 0.898 ? 1.0 : 0.0;
    float rough = roughnessOf(smoothness);
    vec3 F0 = specularF0(f0, alb);
    float dither = z < HAND_Z ? 0.5 : ditherAt(gl_FragCoord.xy, 0); // held items are not smoothed over time
    vec3 world = pp + cameraPosition;

    if (id == 3) { outColor = vec4(alb * 0.6 * (luminance(ambSide) + 0.02), 1.0); return; }

    vec4 gi = texelFetch(colortex6, px, 0);
    float ao = pow(saturate(gi.a), 1.25 * AO_STRENGTH);
    vec3 aoTint = mix(vec3(ao), vec3(1.0), alb * 0.35 * ao * (1.0 - ao)); // light rebounds in bright corners

    // ---- direct light ----
    float NoL = dot(N, lightDirW);
    float gNoL = dot(geoN, lightDirW);
    vec3 direct = vec3(0.0);
    vec3 spec = vec3(0.0);
#ifdef WORLD_OVERWORLD
    bool lit = (NoL > 0.0 && gNoL > -0.01) || sss > 0.01;
    float skyGate = isEyeInWater == 1 ? 1.0 : smoothstep(0.02, 0.35, lm.y);
    if (lit && luminance(lightCol) > 1.0e-5) {
        vec3 sh = sampleShadow(pp, geoN, gNoL, dither, SHADOW_SAMPLES);
        // past the shadow map, sky light decides
        float far1 = shadowFade(pp);
        sh *= mix(1.0, smoothstep(0.85, 0.97, lm.y), far1);
        sh *= skyGate * cloudShadow(world, lightDirW);
        if (z > HAND_Z && NoL > 0.0) sh *= mix(1.0, contactShadow(vp, dirToView(geoN), dither), sss > 0.5 ? 0.55 : 1.0);
        float diff = saturate(NoL);
        // Burley-style rough edge brightening
        float NoV = saturate(dot(N, V));
        float fd = mix(1.0, (1.0 + 0.5 * pow5(1.0 - NoV)) * (1.0 - 0.15 * pow5(1.0 - diff)), 1.0 - smoothness);
        direct = sh * diff * fd;
        if (sss > 0.01) {
            float back = dot(-V, lightDirW);
            float trans = 0.30 + 1.35 * phaseHG(back, 0.55) * PI;
            vec3 soak = vec3(leafTransmission(pp, dither)) * skyGate * cloudShadow(world, lightDirW);
            vec3 front = sh * mix(saturate(NoL), saturate(NoL * 0.5 + 0.5), 0.45) * 0.85;
            direct = mix(direct, front + soak * trans * 0.50 * LEAF_GLOW * vec3(1.05, 1.0, 0.55), sss);
        }
        // refracted sunlight under water
    #ifdef CAUSTICS
        float d0 = texelFetch(depthtex0, px, 0).r;
        if (isEyeInWater == 1 || d0 < z) {
            float under = isEyeInWater == 1 ? 1.0 : 1.0 - smoothstep(0.4, 0.8, texture(shadowcolor0, warpShadow(playerToShadow(pp)).xy * 0.5 + 0.5).a);
            vec2 cp = world.xz - lightDirW.xz / max(lightDirW.y, 0.2) * world.y;
            direct *= mix(1.0, causticPattern(cp), under);
        }
    #endif
        if (NoL > 0.0) spec = min(sunSpecular(N, V, lightDirW, F0, rough), vec3(1.1)) * sh * step(0.0, gNoL);
    }
#elif defined WORLD_END
    direct = vec3(saturate(NoL * 0.8 + 0.2)) * ao;
#endif

    // ---- ambient ----
    vec3 amb = ambientFor(ambient(), N) * aoTint;
#ifdef WORLD_OVERWORLD
    amb *= skyLight(lm.y);
#endif
    float hl = handLight(pp) * (0.55 + 0.45 * saturate(dot(N, V)));
    vec3 blk = blockLight(max(lm.x, hl)) * mix(1.0, ao, 0.75);
    vec3 bounce = gi.rgb * GI_STRENGTH * 0.9;
    vec3 diffuse = direct * lightCol + amb + blk + bounce + minimumLight() * ao;

    vec3 col = alb * diffuse * (1.0 - metal * 0.92);
    col += spec * lightCol;
    // lit blocks glow in their own colour
    col += alb * emission * (0.4 + 0.6 * emission) * 7.0 * EMISSION_STRENGTH;
    outColor = vec4(finite(col), 1.0);
}
#endif
