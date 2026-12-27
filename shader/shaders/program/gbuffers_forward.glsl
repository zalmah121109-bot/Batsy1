// Translucent geometry drawn after the lighting passes: glass, water, particles, rain
// Variants: WATER PARTICLE WEATHER HANDW
#define SKY_SAMPLER
#define SHADOW_SAMPLER
#include "/lib/common.glsl"
#include "/lib/atmosphere.glsl"
#include "/lib/brdf.glsl"
#ifdef WATER
#include "/lib/water.glsl"
#endif

#ifdef VSH
in vec4 mc_Entity;

out vec2 uv;
out vec2 lm;
out vec4 tint;
out vec3 playerPos;
out vec3 vNormal;
flat out int blockId;
flat out vec3 lightCol;
flat out vec3 lightDirW;
flat out vec3 ambUp;
flat out vec3 ambSide;
flat out vec3 ambDown;

void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lm = saturate(((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy - 1.0 / 32.0) * 16.0 / 15.0);
    tint = gl_Color;
    vec4 view = gl_ModelViewMatrix * gl_Vertex;
    playerPos = viewToPlayer(view.xyz);
    vNormal = normalize(dirToWorld(gl_NormalMatrix * gl_Normal));
    blockId = 0;
#ifdef WATER
    blockId = int(mc_Entity.x + 0.5);
#endif
#ifdef WEATHER
    // slant the rain
    vec3 w = playerPos + cameraPosition;
    playerPos.xz += (playerPos.y) * vec2(0.10, 0.05) * (0.7 + 0.5 * sin(frameTimeCounter * 0.4));
    view.xyz = playerToView(playerPos);
#endif
    lightDirW = lightDirection();
#ifdef WORLD_OVERWORLD
    lightCol = directLight(lightDirW, sunDirection());
#else
    lightCol = vec3(0.0);
#endif
    Ambient a = makeAmbient(lightCol, lightDirW);
    ambUp = a.up; ambSide = a.side; ambDown = a.down;
    gl_Position = gl_ProjectionMatrix * view;
    gl_Position.xy += vertexJitter(gl_ProjectionMatrix) * gl_Position.w;
}
#endif

#ifdef FSH
#include "/lib/shadows.glsl"
#include "/lib/clouds.glsl"
#include "/lib/materials.glsl"
uniform sampler2D gtexture;

in vec2 uv;
in vec2 lm;
in vec4 tint;
in vec3 playerPos;
in vec3 vNormal;
flat in int blockId;
flat in vec3 lightCol;
flat in vec3 lightDirW;
flat in vec3 ambUp;
flat in vec3 ambSide;
flat in vec3 ambDown;

#ifdef WATER
/* RENDERTARGETS: 13,8 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outWater;
#elif defined WEATHER
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;
#else
/* RENDERTARGETS: 13 */
layout(location = 0) out vec4 outColor;
#endif

void main() {
    vec3 N = normalize(vNormal);
    vec3 V = -normalize(playerPos - eyeOffset());
#ifdef WATER
    outWater = vec4(0.0);
    if (blockId == ID_WATER) {
        if (dot(N, V) < 0.0) N = -N;
        float dist = length(playerPos);
        vec2 wp = playerPos.xz + cameraPosition.xz;
        float up = abs(N.y);
        vec3 wn;
        if (up > 0.5) {
            wn = waterNormal(wp, dist, abs(V.y));
            wn = normalize(vec3(wn.x + N.x, wn.y * sign(N.y), wn.z + N.z));
        } else {
            // falling water runs down the side faces
            vec3 w = playerPos + cameraPosition;
            vec2 q = vec2(w.x + w.z, w.y * 0.35 + frameTimeCounter * 2.2);
            vec3 r = waterNormal(q * 2.4, dist, 0.6);
            vec3 t = normalize(cross(vec3(0.0, 1.0, 0.0), N));
            wn = normalize(N + (t * r.x + vec3(0.0, r.z, 0.0)) * 1.4);
        }
        outColor = vec4(0.0);
        outWater = vec4(encodeWaterNormal(wn), length(playerPos - eyeOffset()), 1.0);
        return;
    }
#endif
    vec4 col = texture(gtexture, uv) * tint;
#ifdef WEATHER
    if (col.a < 0.01) discard;
#else
    if (col.a < 0.02 && blockId != ID_GLASS) discard;
#endif
    vec3 alb = toLinear(col.rgb);
    float dither = ditherAt(gl_FragCoord.xy, 3);
    vec3 world = playerPos + cameraPosition;
    vec3 light = vec3(0.0);
    float sky = skyLight(lm.y);
    float cs = cloudShadow(world, lightDirW);
#if defined PARTICLE || defined WEATHER
    vec3 sh = shadowSimple(playerPos) * cs * smoothstep(0.0, 0.3, lm.y);
    light += lightCol * sh * 0.55;
    light += (ambUp + ambSide) * 0.5 * sky;
    N = vec3(0.0, 1.0, 0.0);
#else
    if (dot(N, V) < 0.0) N = -N;
    float NoL = dot(N, lightDirW);
    vec3 sh = sampleShadow(playerPos, N, abs(NoL), dither, 4) * cs * smoothstep(0.0, 0.3, lm.y);
    light += lightCol * sh * (0.30 + 0.70 * abs(NoL)); // light passes through
    Ambient am; am.up = ambUp; am.side = ambSide; am.down = ambDown;
    light += ambientFor(am, N) * sky;
#endif
#ifndef WORLD_OVERWORLD
    light += ambSide;
#endif
    light += blockLight(max(lm.x, handLight(playerPos))) + minimumLight();
    vec3 c = alb * light;

#ifdef PARTICLE
    // sparks, flames and portal particles arrive with full block light
    float hot = smoothstep(0.93, 1.0, lm.x) * smoothstep(0.25, 0.7, max(alb.r, max(alb.g, alb.b)));
    c += alb * hot * 3.5 * EMISSION_STRENGTH;
#endif
#ifdef WEATHER
    c = mix(c, (ambUp + ambSide) * 0.35 * sky + blockLight(lm.x) * 0.25, 0.7);
    col.a *= 0.55;
#endif
#if defined WATER || defined HANDW
    if (blockId == ID_PORTAL) {
        float s = noise3D(world * 2.3 + vec3(0.0, frameTimeCounter * 0.6, 0.0));
        c = alb * (0.8 + 3.0 * s * s) * EMISSION_STRENGTH * 1.6;
        col.a = 0.80;
    } else {
        Material m = blockMaterial(blockId, alb, uv, N);
        float smo = blockId == 0 ? 0.6 : m.smoothness;
        if (blockId == ID_ICE) {
            // frosty body: mostly opaque, with light spread inside
            col.a = max(col.a, 0.88);
            c = mix(c, c * vec3(0.80, 0.98, 1.08), 0.6);
        }
        float NoV = saturate(dot(N, V));
        float F = 0.04 + 0.96 * pow5(1.0 - NoV);
        vec3 R = reflect(-V, N);
        vec3 refl = skyRadiance(R) * (R.y > 0.0 ? 1.0 : 0.35) * smoothstep(0.55, 0.95, lm.y) * smo;
        vec3 spec = sunSpecular(N, V, lightDirW, vec3(0.04), max(roughnessOf(smo), 0.02)) * lightCol * sh;
        // premultiplied reflection on top of the glass tint
        float a = saturate(col.a + F);
        c = (c * col.a + refl * F + spec) / max(a, 1.0e-3);
        col.a = a;
    }
#endif
    outColor = vec4(finite(c), saturate(col.a));
}
#endif
