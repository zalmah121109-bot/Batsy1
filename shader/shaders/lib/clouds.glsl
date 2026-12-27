#define CLOUD_BASE float(CLOUD_HEIGHT)
const float CLOUD_THICK = 150.0;

vec2 cloudWind() { return vec2(5.5, 2.3) * frameTimeCounter; }

float cloudCoverage(vec2 xz) {
    vec2 p = xz + cloudWind();
    float n = textureLod(noisetex, p / 5200.0, 0.0).g * 0.68;
    n += textureLod(noisetex, p.yx / 1730.0 + 0.37, 0.0).g * 0.32;
    float cover = 0.33 * CLOUD_COVERAGE + 0.30 * rainStrength;
    return saturate((n - (1.0 - cover)) / 0.24 + 0.55);
}
float cloudDensity(vec3 p, bool detail) {
    float h = (p.y - CLOUD_BASE) / CLOUD_THICK;
    if (h <= 0.0 || h >= 1.0) return 0.0;
    float c = cloudCoverage(p.xz);
    if (c <= 0.02) return 0.0;
    // round bases, tops rise with coverage
    float top = mix(0.25, 1.0, c);
    float prof = smoothstep(0.0, 0.10, h) * (1.0 - smoothstep(top * 0.35, top, h));
    float d = c * prof;
    if (d <= 0.01) return 0.0;
    vec3 q = p + vec3(cloudWind().x, -frameTimeCounter * 0.8, cloudWind().y) * 1.15;
    float e = noise3D(q / 46.0) * 0.55 + noise3D(q / 19.0) * 0.28;
    e += detail ? noise3D(q / 7.5) * 0.17 : 0.085;
    d = saturate((d - e * 0.62) / 0.38);
    return d * mix(0.55, 1.0, h) * 0.085 * CLOUD_DENSITY;
}
float cloudShadow(vec3 worldPos, vec3 lightDir) {
#if defined CLOUDS && defined CLOUD_SHADOWS && defined WORLD_OVERWORLD
    float t = (CLOUD_BASE + 30.0 - worldPos.y) / max(lightDir.y, 0.12);
    if (t < 0.0) return 1.0;
    float c = cloudCoverage(worldPos.xz + lightDir.xz * t);
    return mix(1.0, 0.16, smoothstep(0.35, 0.85, c));
#else
    return 1.0;
#endif
}
float cloudLightDepth(vec3 p, vec3 l) {
    float od = 0.0;
    float s = 9.0;
    for (int i = 0; i < 5; i++) {
        p += l * s;
        od += cloudDensity(p, false) * s;
        s *= 1.7;
    }
    return od;
}

// rgb = light, a = transmittance; dist = mean distance to the cloud
vec4 renderClouds(vec3 dir, vec3 lightDir, vec3 light, vec3 ambUp, vec3 ambSide, vec3 fog, float dither, int steps, out float dist) {
    dist = 1.0e5;
    float y0 = CLOUD_BASE - cameraPosition.y;
    float y1 = y0 + CLOUD_THICK;
    float t0;
    float t1;
    if (abs(dir.y) < 1.0e-3) dir.y = dir.y < 0.0 ? -1.0e-3 : 1.0e-3;
    t0 = y0 / dir.y;
    t1 = y1 / dir.y;
    if (t0 > t1) { float s = t0; t0 = t1; t1 = s; }
    t0 = max(t0, 0.0);
    const float MAX_DIST = 9000.0;
    if (t1 <= 0.0 || t0 > MAX_DIST) return vec4(0.0, 0.0, 0.0, 1.0);
    t1 = min(t1, t0 + 900.0);
    float ds = (t1 - t0) / float(steps);
    float cs = dot(dir, lightDir);
    float T = 1.0;
    vec3 col = vec3(0.0);
    float wd = 0.0;
    float ws = 0.0;
    for (int i = 0; i < steps; i++) {
        float t = t0 + (float(i) + dither) * ds;
        vec3 p = cameraPosition + dir * t;
        float d = cloudDensity(p, true);
        if (d <= 1.0e-4) continue;
        float h = (p.y - CLOUD_BASE) / CLOUD_THICK;
        float od = cloudLightDepth(p, lightDir);
        // octaves of scattering: each one deeper, dimmer and more isotropic
        float lum = 0.0;
        float a = 1.0; float b = 1.0; float g = 1.0;
        for (int k = 0; k < 4; k++) {
            float ph = mix(phaseHG(cs, 0.80 * g), phaseHG(cs, -0.25 * g), 0.45);
            lum += b * ph * exp(-od * a);
            a *= 0.42; b *= 0.62; g *= 0.55;
        }
        float powder = 1.0 - 0.55 * exp(-d * 42.0) * saturate(0.6 - 0.4 * cs);
        vec3 S = light * PI * lum * powder * 2.3 + mix(ambSide * 0.55, ambUp * 1.15, h) * 0.75;
        float Ts = exp(-d * ds);
        col += T * (1.0 - Ts) * S;
        wd += t * T * (1.0 - Ts);
        ws += T * (1.0 - Ts);
        T *= Ts;
        if (T < 0.02) { T = 0.0; break; }
    }
    if (ws > 0.0) {
        dist = wd / ws;
        float fade = exp(-sqr(dist / 4200.0));
        col = mix(fog * (1.0 - T), col, fade);
        float edge = 1.0 - smoothstep(0.6, 1.0, dist / MAX_DIST);
        col *= edge;
        T = mix(1.0, T, edge);
    }
    return vec4(col, T);
}

// thin high ice clouds
vec4 cirrus(vec3 dir, vec3 lightDir, vec3 light, vec3 amb) {
    if (dir.y < 0.02) return vec4(0.0, 0.0, 0.0, 1.0);
    vec2 p = (cameraPosition.xz + dir.xz * (3200.0 / dir.y)) + cloudWind() * 3.0;
    vec2 w = vec2(textureLod(noisetex, p / 21000.0, 0.0).g, textureLod(noisetex, p.yx / 17000.0, 0.0).g);
    float n = textureLod(noisetex, p * vec2(1.0, 3.1) / 24000.0 + w * 0.35, 0.0).g * 0.6;
    n += textureLod(noisetex, p * vec2(1.0, 4.0) / 7300.0 + w * 0.6, 0.0).g * 0.4;
    float d = smoothstep(0.56, 0.92, n) * 0.20 * smoothstep(0.02, 0.22, dir.y) * (1.0 - rainStrength);
    float cs = dot(dir, lightDir);
    vec3 S = light * PI * mix(phaseHG(cs, 0.72), 0.0795775, 0.6) * 1.8 + amb * 0.6;
    return vec4(S * d, 1.0 - d);
}
