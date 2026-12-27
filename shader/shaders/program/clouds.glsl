// Half-resolution cloud layer with temporal accumulation
#define SKY_SAMPLER
#define LIGHT_VARYINGS
#include "/lib/common.glsl"
#include "/lib/atmosphere.glsl"
#include "/lib/clouds.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex10;
uniform sampler2D depthtex1;
/* RENDERTARGETS: 10 */
layout(location = 0) out vec4 outClouds;
#if AURORA > 0
// Curtains of light: a thin wavy sheet stretched upward along the ray
vec3 aurora(vec3 dir, float dither) {
    float night = smoothstep(-0.10, -0.28, sunDirW.y) * (1.0 - rainStrength);
#if AURORA == 1
    night *= step(0.60, fract(sin(float(worldDay) * 12.9898 + 4.1) * 43758.5453)); // about two nights in five
#endif
    if (night <= 0.0 || dir.y < 0.04) return vec3(0.0);
    vec3 col = vec3(0.0);
    float t = frameTimeCounter * 0.010;
    for (int i = 0; i < 20; i++) {
        float h = (float(i) + dither) / 20.0;
        vec2 p = dir.xz / (dir.y + 0.12) * (1.0 + h * 0.62);
        vec2 w = vec2(textureLod(noisetex, p * 0.11 + t * 0.30, 0.0).g, textureLod(noisetex, p.yx * 0.13 - t * 0.22, 0.0).g) - 0.5;
        float n = textureLod(noisetex, p * vec2(0.075, 0.21) + w * 0.16 + vec2(t * 0.16, 0.0), 0.0).g;
        float sheet = exp(-abs(n - 0.5) * 11.0);
        float rays = 0.45 + 0.9 * textureLod(noisetex, vec2(p.x * 1.1 + w.x * 0.9, 0.31 + t * 0.5), 0.0).g;
        vec3 tint = mix(vec3(0.10, 1.00, 0.42), vec3(0.18, 0.55, 0.95), smoothstep(0.10, 0.50, h));
        tint = mix(tint, vec3(0.72, 0.20, 0.85), smoothstep(0.45, 1.0, h));
        col += tint * sheet * rays * exp(-h * 2.6) * smoothstep(0.0, 0.07, h);
    }
    float patchy = smoothstep(0.05, 0.50, textureLod(noisetex, dir.xz / (dir.y + 0.35) * 0.12 + t * 0.12 + 0.4, 0.0).g);
    return col / 20.0 * night * patchy * smoothstep(0.04, 0.22, dir.y) * 1.25 * NIGHT_BRIGHTNESS;
}
#endif
void main() {
    outClouds = vec4(0.0, 0.0, 0.0, 1.0);
#if defined CLOUDS || AURORA > 0
    vec3 vd = normalize(screenToView(uv, 1.0));
    vec3 dir = dirToWorld(vd);
    // skip pixels fully covered by terrain
    float open = 0.0;
    for (int i = 0; i < 5; i++) {
        vec2 o = i == 0 ? vec2(0.0) : vec2(i < 3 ? -1.0 : 1.0, (i & 1) == 0 ? -1.0 : 1.0) * 5.0;
        float z = textureLod(depthtex1, uv + o / viewSize(), 0.0).r;
        if (z >= 1.0 || z < HAND_Z) open = 1.0; // the held item moves, the sky behind it must stay ready
        else if (z > HAND_Z) {
            float y = cameraPosition.y + viewToPlayer(screenToView(uv, z)).y;
            if (y > CLOUD_BASE || cameraPosition.y > CLOUD_BASE) open = 1.0;
        }
    }
    if (open < 0.5) { outClouds.a = 2.0; return; } // 2 = nothing stored here
    vec3 amb = ambUp;
    float d;
    float dither = ditherAt(gl_FragCoord.xy, 19);
    vec3 fog = skyRadiance(normalize(vec3(dir.x, max(dir.y, 0.03), dir.z)));
    vec4 c = vec4(0.0, 0.0, 0.0, 1.0);
#ifdef CLOUDS
    c = renderClouds(dir, lightDirW, lightCol, ambUp, ambSide, fog, dither, CLOUD_STEPS, d);
    vec4 hi = cirrus(dir, lightDirW, lightCol, ambUp);
    c.rgb += hi.rgb * c.a;
    c.a *= hi.a;
#else
    d = 1.0e5;
#endif
#if AURORA > 0
    c.rgb += aurora(dir, dither) * c.a;
#endif
    c.rgb = finite(c.rgb);
#ifdef TAA
    vec3 p = reproject(dir * min(d, 9000.0), d > 9.0e4);
    if (onScreen(p.xy)) {
        vec4 old = textureLod(colortex10, p.xy, 0.0);
        if (!any(isnan(old)) && old.a < 1.02) c = mix(old, c, 0.10);
    }
#endif
    outClouds = c;
#endif
}
#endif
