// Half-resolution light shafts and mist. rgb = light, a = transmittance
#define SKY_SAMPLER
#define SHADOW_SAMPLER
#define LIGHT_VARYINGS
#include "/lib/common.glsl"
#include "/lib/atmosphere.glsl"
#include "/lib/clouds.glsl"
#include "/lib/shadows.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D depthtex0;
uniform sampler2D depthtex1;
uniform sampler2D colortex8;
uniform sampler2D colortex13;
#include "/lib/airdepth.glsl"
/* RENDERTARGETS: 4 */
layout(location = 0) out vec4 outFog;
void main() {
    outFog = vec4(0.0, 0.0, 0.0, 1.0);
    float z = airDepth(uv);
    vec3 pp = viewToPlayer(screenToView(uv, z));
    vec3 o = eyeOffset();
    vec3 ray = pp - o;
    bool openSky = textureLod(depthtex1, uv, 0.0).r >= 1.0; // smoke against the sky must not glow brighter than the sky
    float dist = z >= 1.0 ? 1.0e4 : length(ray);
    vec3 dir = normalize(ray);
    float dither = ditherAt(gl_FragCoord.xy, 61);
#ifdef VOLUMETRIC_LIGHT
#ifdef WORLD_OVERWORLD
    bool water = isEyeInWater == 1;
    float len = min(dist, water ? 48.0 : min(shadowDistance, far));
    float cs = dot(dir, lightDirW);
    float ph = water ? mix(phaseHG(cs, 0.72), 0.08, 0.35) : mix(phaseHG(cs, 0.74), phaseHG(cs, 0.10), 0.42);
    vec3 sum = vec3(0.0);
    float T = 1.0;
    float prev = 0.0;
    float morning = exp(-sqr((sunDirW.y - 0.10) / 0.16));
    float night = smoothstep(0.05, -0.15, sunDirW.y);
    float day = smoothstep(0.02, 0.25, sunDirW.y) * (1.0 - rainStrength);
    float sky = skyExposure();
    for (int i = 0; i < VL_STEPS; i++) {
        float x = (float(i) + dither) / float(VL_STEPS);
        float x1 = float(i + 1) / float(VL_STEPS);
        float t = pow(x, 1.6) * len;
        float seg = (pow(x1, 1.6) - pow(float(i) / float(VL_STEPS), 1.6)) * len;
        vec3 p = o + dir * t;
        vec3 w = p + cameraPosition;
        vec3 sh = shadowSimple(p);
        float dn;
        if (water) {
            dn = 0.034;
            // the moving surface focuses light into separate beams
            vec2 cp = w.xz - lightDirW.xz / max(lightDirW.y, 0.2) * w.y;
            sh *= exp(-WATER_ABSORB * t * 0.6) * sqr(causticPattern(cp * 0.55)) * 1.5;
        } else {
            float h = exp(-max(w.y - 62.0, 0.0) / 26.0);
            float n = noise3D(w * vec3(0.045, 0.09, 0.045) + vec3(0.25, 0.0, 0.1) * frameTimeCounter);
            dn = (0.0018 + 0.0034 * day * h * (0.45 + 0.9 * n) + 0.0085 * morning * h * smoothstep(0.25, 0.75, n) + 0.0022 * night * h + 0.0036 * rainStrength) * FOG_DENSITY;
            sh *= cloudShadow(w, lightDirW);
        }
        vec3 S = lightCol * sh * ph * PI * VL_STRENGTH * (water ? 1.0 : 1.55) + (water ? vec3(0.0) : ambSide * 0.34 * sky);
        float Ts = exp(-dn * seg);
        sum += S * T * (1.0 - Ts);
        T *= mix(Ts, 1.0, 0.45); // mist glows more than it hides
    }
#ifdef SUN_RAYS
    // light streaming through gaps in leaves, traced toward the sun on screen
    vec3 sv = dirToView(lightDirW);
    if (!water && sv.z < -0.05 && cs > 0.2) {
        vec2 sunUV = viewToScreen(sv * 100.0).xy;
        vec2 st = (sunUV - uv) * min(1.0, 0.55 / max(length(sunUV - uv), 1.0e-4)) / 20.0;
        float open = 0.0;
        float wsum = 0.0;
        for (int i = 0; i < 20; i++) {
            vec2 q = uv + st * (float(i) + dither);
            float k = 1.0 - float(i) / 28.0;
            wsum += k;
            if (!onScreen(q)) continue;
            float zq = airDepth(q);
            open += k * (zq >= 1.0 || zq < HAND_Z ? 1.0 : 0.0);
        }
        open /= wsum;
        float halo = pow(saturate(cs), 7.0) * 0.024 + pow(saturate(cs), 40.0) * 0.045;
        float clear = cloudShadow(cameraPosition, lightDirW);
        sum += lightCol * open * halo * VL_STRENGTH * clear * (0.35 + 0.65 * skyExposure()) * (openSky ? 0.35 : 1.0);
    }
#endif
    if (openSky && !water) sum *= mix(1.0, 0.38, day); // the sky already contains its own haze
    outFog = vec4(finite(sum), T);
#else
    float len = min(dist, far);
    float dens = FOG_DENSITY * 0.010;
    vec3 fogC = skyRadiance(vec3(dir.x, 0.05, dir.z));
  #ifdef WORLD_NETHER
    float T = 1.0;
    vec3 sum = vec3(0.0);
    for (int i = 0; i < VL_STEPS; i++) {
        float t = (float(i) + dither) / float(VL_STEPS) * len;
        vec3 w = o + dir * t + cameraPosition;
        float n = noise3D(w * 0.06 + vec3(0.12, -0.25, 0.07) * frameTimeCounter) * 0.65 + noise3D(w * 0.17) * 0.35;
        float dn = dens * (0.25 + 1.6 * smoothstep(0.40, 0.80, n));
        float Ts = exp(-dn * len / float(VL_STEPS));
        vec3 heat = vec3(0.34, 0.07, 0.015) * exp(-max(w.y - 32.0, 0.0) / 16.0);
        sum += (fogC + heat * 0.5) * T * (1.0 - Ts);
        T *= Ts;
    }
    outFog = vec4(finite(sum), T);
  #else
    float T = exp(-dens * 0.35 * len);
    outFog = vec4(finite(vec3(0.050, 0.034, 0.080) * (1.0 - T)), T);
  #endif
#endif
#endif
}
#endif
