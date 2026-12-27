// Water surface (refraction, absorption, reflection) and distance fog
#define SKY_SAMPLER
#define SHADOW_SAMPLER
#define LIGHT_VARYINGS
#include "/lib/common.glsl"
#include "/lib/atmosphere.glsl"
#include "/lib/clouds.glsl"
#include "/lib/brdf.glsl"
#include "/lib/shadows.glsl"
#include "/lib/water.glsl"
#include "/lib/ssr.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex0;
uniform sampler2D colortex2;
uniform sampler2D colortex4;
uniform sampler2D colortex8;
uniform sampler2D colortex13;
uniform sampler2D depthtex0;
uniform sampler2D depthtex1;
#include "/lib/airdepth.glsl"
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

vec4 upsampleFog(float z0) {
    // depth-aware upsampling keeps shafts from leaking over edges
    vec2 hs = floor(viewSize() * 0.5);
    vec2 p = uv * hs - 0.5;
    vec2 b = floor(p);
    vec2 f = p - b;
    float l0 = -screenToView(uv, z0).z;
    vec4 s = vec4(0.0);
    float w = 0.0;
    for (int i = 0; i < 4; i++) {
        vec2 o = vec2(i & 1, i >> 1);
        vec2 q = (b + o + 0.5) / hs;
        float l = -screenToView(q, airDepth(q)).z;
        float k = (o.x > 0.5 ? f.x : 1.0 - f.x) * (o.y > 0.5 ? f.y : 1.0 - f.y);
        k = (k + 0.01) / (0.02 + abs(l - l0) / max(l0, 0.1));
        s += textureLod(colortex4, q, 0.0) * k;
        w += k;
    }
    return s / w;
}

vec3 waterScatter(vec3 sunPart) {
    return vec3(0.010, 0.056, 0.094) * (ambUp * 1.1 + sunPart * 0.55);
}

void main() {
    ivec2 px = ivec2(gl_FragCoord.xy);
    float z0 = texelFetch(depthtex0, px, 0).r;
    float z1 = texelFetch(depthtex1, px, 0).r;
    vec3 col = texelFetch(colortex0, px, 0).rgb;
    vec3 p0 = viewToPlayer(screenToView(uv, z0));
    vec3 eye = eyeOffset();
    vec3 dir = normalize(p0 - eye);
    float d0 = length(p0 - eye);
    vec4 wd = texelFetch(colortex8, px, 0);
    float dither = ditherAt(gl_FragCoord.xy, 7);
    bool isWater = wd.a > 0.5;
    float skyL = 1.0;
    vec4 glass = texelFetch(colortex13, px, 0);
    bool glassFront = !isWater || d0 < wd.z - 0.06 - wd.z * 0.01;

    if (isWater) {
        vec3 N = decodeWaterNormal(wd.xy);
        float dw = abs(d0 - wd.z) < 0.04 * wd.z + 0.05 ? d0 : wd.z;
        vec3 sp = eye + dir * dw;
        vec3 V = -dir;
        vec3 geo = abs(N.y) > 0.5 ? vec3(0.0, sign(N.y), 0.0) : N;
        skyL = smoothstep(0.0, 0.6, unpack2x8(texelFetch(colortex2, px, 0).z).y);
        if (z1 >= 1.0) skyL = 1.0;
        float open = max(skyL, skyExposure());

        // refraction shifts the picture behind the surface
        vec3 back = viewToPlayer(screenToView(uv, z1));
        float gap = distance(back, sp);
        vec2 off = (dirToView(N) - dirToView(geo)).xy * vec2(1.0, viewWidth / viewHeight) * 0.42 * min(gap, 3.0) / max(dw, 1.0);
        vec2 ruv = uv + off;
        float rz = textureLod(depthtex1, ruv, 0.0).r;
        vec3 rp = viewToPlayer(screenToView(ruv, rz));
        if (!onScreen(ruv) || length(rp - eye) < dw || rz < HAND_Z) { ruv = uv; rz = z1; rp = back; }
        vec3 through = textureLod(colortex0, ruv, 0.0).rgb;
        if (!glassFront) {
            vec4 g = textureLod(colortex13, ruv, 0.0);
            through = through * (1.0 - g.a) + g.rgb;
        }
        float thick = rz >= 1.0 ? 64.0 : distance(rp, sp);

        float cosV = saturate(dot(N, V));
        float F = 0.02 + 0.98 * pow5(1.0 - cosV);
        vec3 sh = sampleShadow(sp + geo * 0.05, geo, abs(lightDirW.y), dither, 4) * cloudShadow(sp + cameraPosition, lightDirW);

        if (isEyeInWater == 1) {
            // Snell's window seen from below
            float s2 = 1.7689 * (1.0 - cosV * cosV);
            F = s2 >= 1.0 ? 1.0 : mix(F, 1.0, smoothstep(0.80, 1.0, s2));
        } else {
            vec3 T = exp(-WATER_ABSORB * thick * 1.15);
            float haze = exp(-0.14 / WATER_CLARITY * thick);
            float forward = 0.5 + 4.0 * phaseHG(dot(dir, lightDirW), 0.6);
            vec3 sc = waterScatter(lightCol * sh * forward * max(lightDirW.y, 0.15)) * mix(0.15, 1.0, open);
            // sun shining through the wave crests
            if (abs(geo.y) > 0.5) {
                vec2 wp = (sp + cameraPosition).xz;
                float crest = smoothstep(0.02, 0.30, 1.0 - abs(N.y) + 0.12 * waveSwell(wp)) * min(WATER_WAVES, 1.5);
                float thru = pow(saturate(dot(dir, normalize(lightDirW + vec3(0.0, -0.25, 0.0))) * 0.5 + 0.5), 3.0);
                sc += lightCol * sh * vec3(0.010, 0.085, 0.070) * crest * (0.25 + 1.3 * thru);
            }
            through = through * T * mix(haze, 1.0, 0.45) + sc * (1.0 - T * haze);
        }

        vec3 R = reflect(dir, N);
        if (dot(R, geo) < 0.02) R = normalize(R + geo * (0.02 - dot(R, geo)) * 1.5);
        vec3 refl;
        if (isEyeInWater == 1) {
            refl = waterScatter(lightCol * 0.4) * 2.0;
        } else {
            refl = skyRadiance(R);
#if defined WORLD_OVERWORLD && defined CLOUDS && defined REFLECT_CLOUDS
            float cd;
            vec4 cl = renderClouds(R, lightDirW, lightCol, ambUp, ambSide, refl, 0.5, 9, cd);
            refl = refl * cl.a + cl.rgb;
#endif
            refl *= mix(0.04, 1.0, open);
        }
#ifdef SSR
        vec3 h = traceScreen(depthtex1, playerToView(sp + geo * 0.03), dirToView(R), 0.35 + 0.3 * dither, SSR_STEPS);
        if (h.z > 0.5) refl = mix(refl, min(textureLod(colortex0, h.xy, 0.0).rgb, vec3(24.0)), screenEdgeFade(h.xy));
#endif
        vec3 wcol = mix(through, refl, F);
        if (isEyeInWater != 1) {
            wcol += sunSpecular(N, V, lightDirW, vec3(0.02), 0.010 + 0.0010 * min(dw, 60.0)) * lightCol * sh * step(0.01, lightDirW.y);
            // foam where the water gets shallow
            if (abs(geo.y) > 0.5 && z1 < 1.0) {
                float vd = sp.y - back.y;
                vec2 fp = (sp + cameraPosition).xz;
                float fn = textureLod(noisetex, fp / 13.0 + frameTimeCounter * 0.006, 0.0).g * 0.6 + textureLod(noisetex, fp.yx / 5.0 - frameTimeCounter * 0.01, 0.0).g * 0.4;
                float foam = smoothstep(0.52, 0.68, fn + 0.20 * (1.0 - saturate(vd / 0.30))) * (1.0 - smoothstep(0.03, 0.32, vd)) * step(0.0, vd);
                wcol = mix(wcol, (lightCol * sh * max(lightDirW.y, 0.0) + ambUp * open) * 0.75, foam * 0.55);
            }
        }
        col = wcol;
        d0 = min(d0, dw);
        if (z0 >= 1.0) z0 = 0.9999;
    }
    // ice, glass and particles lie over the finished water
    if (glassFront) col = col * (1.0 - saturate(glass.a)) + glass.rgb;

    // the air behind thin smoke and glass keeps its own fog
    if (!isWater && z0 < z1 && z0 > HAND_Z) {
        vec3 b0 = viewToPlayer(screenToView(uv, z1));
        d0 = mix(z1 >= 1.0 ? 400.0 : length(b0 - eye), d0, saturate(glass.a));
        if (glass.a < 0.5) { z0 = z1; p0 = b0; }
    }

    // ---- what the camera is submerged in ----
    if (isEyeInWater == 1) {
        float t = min(d0, 160.0);
        vec3 T = exp(-WATER_ABSORB * t * 0.85);
        vec3 sc = waterScatter(lightCol * max(lightDirW.y, 0.1) * 0.5) * (0.12 + 0.88 * skyExposure());
        col = col * T + sc * (1.0 - T);
    } else if (isEyeInWater == 2) {
        col = mix(vec3(2.6, 0.55, 0.06), col, exp(-d0 * 2.2));
    } else if (isEyeInWater == 3) {
        col = mix(ambUp * 0.8, col, exp(-d0 * 1.4));
    }
#ifdef WORLD_OVERWORLD
    else if (z0 < 1.0) {
        // air between the eye and the terrain takes the colour of the sky behind it
        float edge = smoothstep(0.72, 0.98, length(p0.xz) / far);
        float air = 1.0 - exp(-pow(d0 / 620.0, 1.25) * FOG_DENSITY * (1.0 + 5.0 * rainStrength));
        float k = isWater ? air : max(air, edge * edge);
        k = max(k, edge * edge);
        vec3 fc = skyRadiance(normalize(vec3(dir.x, max(dir.y, 0.015), dir.z)));
        fc *= mix(1.0, 0.55, rainStrength); // rain clouds are darker than the clear haze
        col = mix(col, fc, k * mix(0.0, 1.0, max(skyExposure(), smoothstep(48.0, 96.0, d0) * step(50.0, cameraPosition.y))));
    }
#else
    else if (z0 < 1.0) {
        float edge = smoothstep(0.65, 0.98, length(p0) / far);
        col = mix(col, skyRadiance(dir), edge);
    }
#endif

    vec4 fog = upsampleFog(z0);
    col = col * fog.a + fog.rgb;

#if defined STORMS && defined WORLD_OVERWORLD
    // flying sand, snow or rain haze during a thunderstorm; walls and roofs keep it out
    float shelter = smoothstep(0.15, 0.85, skyExposure());
    float power = thunderStrength * shelter;
    if (power > 0.01 && isEyeInWater == 0) {
        float hd = z0 >= 1.0 && !isWater ? 400.0 : d0;
        float gust = 0.72 + 0.28 * sin(frameTimeCounter * 0.9) * sin(frameTimeCounter * 0.37 + 1.0);
        // torn streaks rush past, stretched along the wind
        vec3 q = dir * min(hd, 14.0) + cameraPosition;
        q.xz += vec2(0.83, 0.56) * -frameTimeCounter * 13.0;
        float streak = noise3D(q * vec3(0.16, 0.50, 0.16)) * 0.65 + noise3D(q * vec3(0.45, 1.3, 0.45)) * 0.35;
        float wetK = saturate(1.0 - zubrDry - zubrCold);
        float dens = (zubrDry * 0.070 + zubrCold * 0.080 + wetK * 0.011) * gust * (0.45 + 1.1 * streak);
        float up = mix(1.0, 0.42, saturate(dir.y * 1.2)); // thinner overhead
        float k = (1.0 - exp(-hd * dens * up)) * power;
        vec3 light = (ambUp + ambSide) * 0.62 + lightCol * 0.9;
        vec3 tone = zubrDry * vec3(1.02, 0.66, 0.34) + zubrCold * vec3(0.95, 1.02, 1.12) + wetK * vec3(0.72, 0.80, 0.90);
        col = mix(col, light * tone * (0.75 + 0.5 * streak), k * 0.97);
    }
#endif

    // status effects
    float dark = max(blindness, darknessFactor * 0.85);
    if (dark > 0.0) col *= mix(1.0, exp(-min(d0, 200.0) * 0.45), dark);
    outColor = vec4(finite(col), 1.0);
}
#endif
