// Physically based single scattering (Rayleigh, Mie, ozone) with a multiple-scattering term
const float PLANET_R = 6371.0e3;
const float ATMOS_R = 6461.0e3;
const vec3 BETA_R = vec3(5.802e-6, 13.558e-6, 33.1e-6);
const float BETA_M = 3.6e-6;
const vec3 BETA_O = vec3(0.650e-6, 1.881e-6, 0.085e-6);
const vec3 SUN_E = vec3(20.6, 18.9, 16.9);
#define MOON_E (vec3(0.150, 0.205, 0.310) * NIGHT_BRIGHTNESS)
const vec2 SKY_LUT = vec2(256.0, 128.0);

vec3 sunDirection() { return normalize(dirToWorld(sunPosition)); }
vec3 lightDirection() { return normalize(dirToWorld(shadowLightPosition)); }
float moonGlow() { return 1.0 - 0.6 * (1.0 - abs(float(moonPhase) - 4.0) / 4.0); }

float phaseR(float c) { return 0.0596831 * (1.0 + c * c); }
float phaseHG(float c, float g) {
    float g2 = g * g;
    return 0.0795775 * (1.0 - g2) / pow(max(1.0 + g2 - 2.0 * g * c, 1.0e-4), 1.5);
}

#ifdef WORLD_OVERWORLD
vec3 airDensity(float h) { return vec3(exp(-h / 8000.0), exp(-h / 1200.0), max(0.0, 1.0 - abs(h - 25000.0) / 15000.0)); }

float atmosExit(vec3 p, vec3 d, float r) {
    float b = dot(p, d);
    float c = dot(p, p) - r * r;
    float q = b * b - c;
    return q < 0.0 ? -1.0 : -b + sqrt(q);
}
vec3 opticalLoss(vec3 od) { return exp(-(BETA_R * od.x + BETA_M * 1.1 * od.y + BETA_O * od.z)); }

vec3 lightTransmittance(vec3 p, vec3 d) {
    float len = atmosExit(p, d, ATMOS_R);
    // soft planet shadow
    float r = length(p);
    float mu = dot(p, d) / r;
    float horizon = -sqrt(max(0.0, 1.0 - sqr(min(PLANET_R / r, 1.0))));
    float vis = smoothstep(horizon - 0.012, horizon + 0.006, mu);
    if (vis <= 0.0) return vec3(0.0);
    vec3 od = vec3(0.0);
    float prev = 0.0;
    for (int i = 0; i < 8; i++) {
        float t = float(i + 1) / 8.0;
        t = t * t * len;
        float m = 0.5 * (prev + t);
        od += airDensity(max(length(p + d * m) - PLANET_R, 0.0)) * (t - prev);
        prev = t;
    }
    return opticalLoss(od) * vis;
}

vec3 atmosphere(vec3 dir, vec3 sunDir) {
    vec3 o = vec3(0.0, PLANET_R + 400.0, 0.0);
    float len = atmosExit(o, dir, ATMOS_R);
    float b = dot(o, dir);
    float q = b * b - (dot(o, o) - PLANET_R * PLANET_R);
    if (q > 0.0 && b < 0.0) len = -b - sqrt(q);
    float cs = dot(dir, sunDir);
    float pR = phaseR(cs);
    float pRm = pR;
    float pM = phaseHG(cs, 0.76);
    float pMm = phaseHG(-cs, 0.70);
    vec3 od = vec3(0.0);
    vec3 sum = vec3(0.0);
    float prev = 0.0;
    for (int i = 0; i < 24; i++) {
        float t = float(i + 1) / 24.0;
        t = t * t * len;
        float ds = t - prev;
        vec3 p = o + dir * (prev + 0.5 * ds);
        prev = t;
        float h = max(length(p) - PLANET_R, 0.0);
        vec3 dn = airDensity(h) * ds;
        od += dn * 0.5;
        vec3 T = opticalLoss(od);
        od += dn * 0.5;
        vec3 sR = BETA_R * dn.x;
        float sM = BETA_M * dn.y;
        vec3 Ls = SUN_E * lightTransmittance(p, sunDir);
        vec3 Lm = MOON_E * moonGlow() * lightTransmittance(p, -sunDir);
        // energy scattered more than once, treated as isotropic
        vec3 multi = (sR + sM) * 0.0795775;
        sum += T * (Ls * (sR * pR + sM * pM + multi * 0.55) + Lm * (sR * pRm + sM * pMm + multi * 0.55));
    }
    vec3 airglow = vec3(0.00070, 0.00105, 0.00190) * NIGHT_BRIGHTNESS * (1.0 - 0.6 * saturate(dir.y));
    vec3 sky = sum + airglow;
    float l = luminance(sky);
    sky = max(mix(vec3(l), sky, 1.22), sky * 0.4);
    return mix(sky, vec3(0.92, 0.97, 1.05) * l * mix(0.42, 0.30, saturate(dir.y)), rainStrength * 0.93);
}

vec2 skyUV(vec3 d) {
    float az = atan(d.z, d.x) / TAU + 0.5;
    float el = asin(clamp(d.y, -1.0, 1.0)) / (0.5 * PI);
    float v = 0.5 + 0.5 * sign(el) * sqrt(abs(el));
    return (vec2(az, v) * (SKY_LUT - 1.0) + 0.5) / SKY_LUT;
}
vec3 skyDirFromUV(vec2 uv) {
    vec2 q = (uv * SKY_LUT - 0.5) / (SKY_LUT - 1.0);
    float az = (q.x - 0.5) * TAU;
    float e = q.y * 2.0 - 1.0;
    float el = sign(e) * e * e * 0.5 * PI;
    return vec3(cos(az) * cos(el), sin(el), sin(az) * cos(el));
}
vec3 directLight(vec3 lightDir, vec3 sunDir) {
    vec3 T = lightTransmittance(vec3(0.0, PLANET_R + 400.0, 0.0), lightDir);
    vec3 E = dot(lightDir, sunDir) > 0.0 ? SUN_E : MOON_E * moonGlow();
    return E * T / PI * smoothstep(0.0, 0.06, lightDir.y) * (1.0 - 0.96 * rainStrength);
}
#endif

#ifdef SKY_SAMPLER
uniform sampler2D colortex7;

vec3 endSky(vec3 d) {
    float n = noise3D(d * 3.0 + 7.0) * 0.55 + noise3D(d * 7.0) * 0.3 + noise3D(d * 15.0) * 0.15;
    float band = exp(-sqr(d.y - 0.25 * sin(atan(d.z, d.x) * 2.0)) * 5.0);
    vec3 c = vec3(0.030, 0.018, 0.050);
    c += vec3(0.20, 0.07, 0.34) * smoothstep(0.42, 0.85, n) * band;
    c += vec3(0.05, 0.16, 0.24) * smoothstep(0.55, 0.9, noise3D(d * 5.0 + 31.0)) * band;
    return c;
}
vec3 skyRadiance(vec3 d) {
#if defined WORLD_NETHER
    return toLinear(fogColor) * 0.42 + vec3(0.012, 0.004, 0.003);
#elif defined WORLD_END
    return endSky(d);
#else
    return textureLod(colortex7, skyUV(d), 0.0).rgb;
#endif
}

struct Ambient { vec3 up; vec3 side; vec3 down; };

Ambient makeAmbient(vec3 light, vec3 lightDir) {
    Ambient a;
#if defined WORLD_NETHER
    a.up = skyRadiance(vec3(0.0, 1.0, 0.0)) * 0.55 + vec3(0.050, 0.026, 0.018);
    a.side = a.up * 0.85;
    a.down = a.up * vec3(1.35, 1.0, 0.8);
#elif defined WORLD_END
    a.up = vec3(0.085, 0.065, 0.120);
    a.side = vec3(0.060, 0.045, 0.095);
    a.down = vec3(0.035, 0.025, 0.055);
#else
    vec3 u = skyRadiance(vec3(0.0, 1.0, 0.0));
    vec3 s = vec3(0.0);
    vec3 m = vec3(0.0);
    for (int i = 0; i < 6; i++) {
        float t = float(i) * TAU / 6.0;
        s += min(skyRadiance(normalize(vec3(cos(t), 0.18, sin(t)))), vec3(8.0));
        m += min(skyRadiance(normalize(vec3(cos(t + 0.5), 0.9, sin(t + 0.5)))), vec3(8.0));
    }
    s /= 6.0; m /= 6.0;
    // light bounced around the landscape is less blue than the sky itself
    u = mix(vec3(luminance(u)), u, 0.68); m = mix(vec3(luminance(m)), m, 0.68); s = mix(vec3(luminance(s)), s, 0.75);
    a.up = u * 0.25 + m * 0.5 + s * 0.25;
    vec3 ground = (light * max(lightDir.y, 0.0) + a.up) * vec3(0.20, 0.19, 0.14);
    a.side = s * 0.40 + m * 0.20 + ground * 0.40;
    a.down = ground;
#endif
    return a;
}
vec3 ambientFor(Ambient a, vec3 n) {
    return n.y > 0.0 ? mix(a.side, a.up, n.y) : mix(a.side, a.down, -n.y);
}
#endif
