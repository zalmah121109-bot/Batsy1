#include "/lib/settings.glsl"

uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform mat4 gbufferProjection;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferPreviousModelView;
uniform mat4 gbufferPreviousProjection;
uniform mat4 shadowModelView;
uniform mat4 shadowModelViewInverse;
uniform mat4 shadowProjection;
uniform mat4 shadowProjectionInverse;
uniform vec3 cameraPosition;
uniform vec3 previousCameraPosition;
uniform vec3 sunPosition;
uniform vec3 shadowLightPosition;
uniform vec3 fogColor;
uniform ivec2 eyeBrightnessSmooth;
uniform float viewWidth;
uniform float viewHeight;
uniform float near;
uniform float far;
uniform float frameTimeCounter;
uniform float frameTime;
uniform float rainStrength;
uniform float thunderStrength;
uniform float zubrDry;
uniform float zubrCold;
uniform float wetness;
uniform float nightVision;
uniform float blindness;
uniform float darknessFactor;
uniform int frameCounter;
uniform int isEyeInWater;
uniform int moonPhase;
uniform int worldDay;
uniform int heldBlockLightValue;
uniform int heldBlockLightValue2;
uniform sampler2D noisetex;
uniform sampler2D waterMap;

const float PI = 3.14159265;
const float TAU = 6.28318531;

#define saturate(x) clamp(x, 0.0, 1.0)

vec2 viewSize() { return vec2(viewWidth, viewHeight); }
float sqr(float x) { return x * x; }
float pow5(float x) { float y = x * x; return y * y * x; }
float luminance(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
vec3 toLinear(vec3 c) { return pow(max(c, vec3(0.0)), vec3(2.2)); }
vec3 toGamma(vec3 c) { return pow(max(c, vec3(0.0)), vec3(1.0 / 2.2)); }
vec3 finite(vec3 c) {
    if (any(isnan(c)) || any(isinf(c))) return vec3(0.0);
    return clamp(c, vec3(0.0), vec3(6.0e4));
}

// ---------- packing ----------
vec2 octWrap(vec2 v) { return (1.0 - abs(v.yx)) * vec2(v.x >= 0.0 ? 1.0 : -1.0, v.y >= 0.0 ? 1.0 : -1.0); }
vec2 encodeNormal(vec3 n) {
    n /= abs(n.x) + abs(n.y) + abs(n.z);
    vec2 e = n.z >= 0.0 ? n.xy : octWrap(n.xy);
    return e * 0.5 + 0.5;
}
vec3 decodeNormal(vec2 e) {
    e = e * 2.0 - 1.0;
    vec3 n = vec3(e, 1.0 - abs(e.x) - abs(e.y));
    if (n.z < 0.0) n.xy = octWrap(n.xy);
    return normalize(n);
}
float pack2x8(vec2 v) { v = floor(saturate(v) * 255.0 + 0.5); return (v.x * 256.0 + v.y) / 65535.0; }
vec2 unpack2x8(float p) { float v = floor(p * 65535.0 + 0.5); float h = floor(v / 256.0); return vec2(h, v - h * 256.0) / 255.0; }

// ---------- noise ----------
// noisetex: R = blue noise, G = tiling fbm, B = white noise, A = B shifted by (37, 239)
float blueNoise(ivec2 p) { return texelFetch(noisetex, p & 127, 0).r; }
float ditherAt(vec2 frag, int seed) {
    float n = blueNoise(ivec2(frag) + ivec2(seed * 47, seed * 83));
#ifdef TAA
    n = fract(n + 0.61803399 * float(frameCounter & 63));
#endif
    return n;
}
float noise3D(vec3 x) {
    vec3 p = floor(x);
    vec3 f = x - p;
    f = f * f * (3.0 - 2.0 * f);
    vec2 uv = p.xy + vec2(37.0, 239.0) * p.z + f.xy + 0.5;
    vec2 v = textureLod(noisetex, uv / 256.0, 0.0).ba;
    return mix(v.x, v.y, f.z);
}
float hash13(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}
vec2 waveSlope(vec2 p, float tile, float ang, vec2 drift) {
    float c = cos(ang);
    float s = sin(ang);
    vec2 q = vec2(c * p.x + s * p.y, -s * p.x + c * p.y);
    vec4 t = textureLod(waterMap, fract((q + drift * frameTimeCounter) / tile), 0.0);
    // each slope is stored in two bytes, which blend correctly under filtering
    vec2 g = ((t.xz * 255.0 * 256.0 + t.yw * 255.0) / 65535.0 - 0.5) * 8.0;
    return vec2(c * g.x - s * g.y, s * g.x + c * g.y);
}
vec2 vogel(int i, int n, float rot) {
    float r = sqrt((float(i) + 0.5) / float(n));
    float a = float(i) * 2.39996323 + rot;
    return r * vec2(cos(a), sin(a));
}
mat3 basisFrom(vec3 n) {
    vec3 up = abs(n.y) < 0.99 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0);
    vec3 t = normalize(cross(up, n));
    return mat3(t, cross(n, t), n);
}

// ---------- jitter and spaces ----------
float halton(int i, int b) {
    float f = 1.0;
    float r = 0.0;
    for (int k = 0; k < 6; k++) {
        if (i <= 0) break;
        f /= float(b);
        r += f * float(i % b);
        i /= b;
    }
    return r;
}
vec2 taaJitter() { // in NDC
#ifdef TAA
    int i = (frameCounter % 16) + 1;
    return (vec2(halton(i, 2), halton(i, 3)) - 0.5) * 2.0 / viewSize();
#else
    return vec2(0.0);
#endif
}

// Iris squeezes the depth of held items, which shows in their projection matrix
vec2 vertexJitter(mat4 proj) { return abs(proj[2].z) < 0.5 ? vec2(0.0) : taaJitter(); }

const float HAND_Z = 0.56;
vec3 projDiv(mat4 m, vec3 p) { vec4 h = m * vec4(p, 1.0); return h.xyz / h.w; }

vec3 screenToView(vec2 uv, float z) {
    vec3 ndc = vec3(uv, z) * 2.0 - 1.0;
    if (z < HAND_Z) ndc.z /= 0.125; else ndc.xy -= taaJitter();
    return projDiv(gbufferProjectionInverse, ndc);
}
vec3 viewToScreen(vec3 v) { // matches the jittered buffers of this frame
    vec3 ndc = projDiv(gbufferProjection, v);
    ndc.xy += taaJitter();
    return ndc * 0.5 + 0.5;
}
vec3 viewToPlayer(vec3 v) { return (gbufferModelViewInverse * vec4(v, 1.0)).xyz; }
vec3 playerToView(vec3 p) { return (gbufferModelView * vec4(p, 1.0)).xyz; }
vec3 dirToWorld(vec3 d) { return mat3(gbufferModelViewInverse) * d; }
vec3 dirToView(vec3 d) { return mat3(gbufferModelView) * d; }
vec3 eyeOffset() { return gbufferModelViewInverse[3].xyz; }

// uv of the previous frame; z = previous view distance
vec3 reproject(vec3 playerPos, bool sky) {
    vec3 p = playerPos;
    if (!sky) p += cameraPosition - previousCameraPosition;
    vec4 v = gbufferPreviousModelView * vec4(p, 1.0);
    vec4 c = gbufferPreviousProjection * v;
    if (c.w <= 0.0) return vec3(-1.0, -1.0, 0.0);
    return vec3(c.xy / c.w * 0.5 + 0.5, length(v.xyz));
}
bool onScreen(vec2 uv) { return all(greaterThan(uv, vec2(0.0))) && all(lessThan(uv, vec2(1.0))); }
float skyExposure() { return saturate(float(eyeBrightnessSmooth.y) / 240.0); }
