float shadowWarp(vec2 p) { return length(p) * 0.88 + 0.12; }
vec3 warpShadow(vec3 p) { p.xy /= shadowWarp(p.xy); p.z *= 0.25; return p; }

// Bright threads where the slopes of two wave layers cancel out
float causticPattern(vec2 p) {
    vec2 a = waveSlope(p, 23.0, 0.4, vec2(0.55, 0.30));
    vec2 b = waveSlope(p, 17.0, 2.9, vec2(0.42, -0.36));
    vec2 g = a + b;
    float l1 = exp(-abs(g.x + g.y * 0.3) * 1.5);
    float l2 = exp(-abs(g.y - g.x * 0.3) * 1.5);
    return 0.42 + 1.25 * l1 * l1 * (0.35 + l2) + 0.55 * l2 * l2;
}

#ifdef SHADOW_SAMPLER
uniform sampler2D shadowtex0;
uniform sampler2D shadowtex1;
uniform sampler2D shadowcolor0;

#define WATER_ABSORB (vec3(0.30, 0.080, 0.046) / WATER_CLARITY)

vec3 playerToShadow(vec3 p) {
    return (shadowProjection * (shadowModelView * vec4(p, 1.0))).xyz;
}
float shadowFade(vec3 playerPos) {
    return smoothstep(0.80, 0.97, length(playerPos.xz) / shadowDistance);
}

vec3 shadowTap(vec3 s, vec3 worldPos, float blocksPerZ) {
    float lit0 = step(s.z, texture(shadowtex0, s.xy).r);
#ifdef COLORED_SHADOWS
    if (lit0 < 0.5) {
        float lit1 = step(s.z, texture(shadowtex1, s.xy).r);
        if (lit1 < 0.5) return vec3(0.0);
        vec4 c = texture(shadowcolor0, s.xy);
        if (c.a > 0.65) return c.rgb;
        float depth = max(0.0, s.z - texture(shadowtex0, s.xy).r) * blocksPerZ;
        return exp(-WATER_ABSORB * depth) * 0.95;
    }
#endif
    return vec3(lit0);
}

// Percentage-closer soft shadows: contact stays sharp, distance blurs
vec3 sampleShadow(vec3 playerPos, vec3 geoN, float NoL, float dither, int samples) {
#if defined SHADOWS && defined WORLD_OVERWORLD
    float fade = shadowFade(playerPos);
    if (fade >= 1.0) return vec3(1.0);
    vec3 s0 = playerToShadow(playerPos);
    float warp = shadowWarp(s0.xy);
    float texel = 2.0 * shadowDistance / float(shadowMapResolution) * warp;
    vec3 p = playerPos + geoN * (texel * (1.4 + 1.6 * (1.0 - saturate(NoL))) + 0.015);
    vec3 clip = playerToShadow(p);
    float blocksPerZ = abs(2.0 / shadowProjection[2].z) / 0.25;
    float toClip = shadowProjection[0].x;
    float rot = dither * TAU;

    float radius = texel * 1.1;
#if SHADOW_SAMPLES >= 8
    if (SHADOW_SOFTNESS > 0.01 && samples >= 6) {
        float search = 0.55 * SHADOW_SOFTNESS + texel;
        float sum = 0.0;
        float cnt = 0.0;
        for (int i = 0; i < 6; i++) {
            vec3 q = clip;
            q.xy += vogel(i, 6, rot + 1.3) * search * toClip;
            q = warpShadow(q) * 0.5 + 0.5;
            float z = texture(shadowtex1, q.xy).r;
            if (z < q.z - 2.0e-5) { sum += (q.z - z) * blocksPerZ; cnt += 1.0; }
        }
        if (cnt > 0.0) radius = clamp(sum / cnt * 0.022 * SHADOW_SOFTNESS, radius, search);
    }
#endif
    vec3 acc = vec3(0.0);
    for (int i = 0; i < samples; i++) {
        vec3 q = clip;
        q.xy += vogel(i, samples, rot) * radius * toClip;
        q = warpShadow(q) * 0.5 + 0.5;
        q.z -= 1.5e-5;
        acc += shadowTap(q, playerPos, blocksPerZ);
    }
    return mix(acc / float(samples), vec3(1.0), fade);
#else
    return vec3(1.0);
#endif
}
// How much sun soaks through leaves: thickness is read from the shadow map
float leafTransmission(vec3 playerPos, float dither) {
#if defined SHADOWS && defined WORLD_OVERWORLD
    vec3 clip = playerToShadow(playerPos);
    float blocksPerZ = abs(2.0 / shadowProjection[2].z) / 0.25;
    float s = 0.0;
    for (int i = 0; i < 4; i++) {
        vec3 q = clip;
        q.xy += vogel(i, 4, dither * TAU) * 0.22 * shadowProjection[0].x;
        q = warpShadow(q) * 0.5 + 0.5;
        float thick = max(0.0, q.z - texture(shadowtex1, q.xy).r) * blocksPerZ;
        s += exp(-thick * 1.15);
    }
    return mix(s * 0.25, 1.0, shadowFade(playerPos));
#else
    return 0.6;
#endif
}
vec3 shadowSimple(vec3 playerPos) {
#if defined SHADOWS && defined WORLD_OVERWORLD
    float fade = shadowFade(playerPos);
    if (fade >= 1.0) return vec3(1.0);
    vec3 q = warpShadow(playerToShadow(playerPos)) * 0.5 + 0.5;
    q.z -= 1.0e-4;
    float blocksPerZ = abs(2.0 / shadowProjection[2].z) / 0.25;
    return mix(shadowTap(q, playerPos, blocksPerZ), vec3(1.0), fade);
#else
    return vec3(1.0);
#endif
}
#endif
