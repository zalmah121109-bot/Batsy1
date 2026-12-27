float distGGX(float NoH, float a) { float a2 = a * a; float d = NoH * NoH * (a2 - 1.0) + 1.0; return a2 / (PI * d * d); }
float visSmith(float NoV, float NoL, float a) {
    float k = a * 0.5;
    return 0.25 / ((NoV * (1.0 - k) + k) * (NoL * (1.0 - k) + k));
}
vec3 fresnel(float c, vec3 f0) { return f0 + (1.0 - f0) * pow5(1.0 - saturate(c)); }
vec3 specularF0(float f0, vec3 albedo) { return f0 > 0.898 ? albedo : vec3(f0); }
float roughnessOf(float smoothness) { return max(sqr(1.0 - smoothness), 0.0022); }

vec3 sunSpecular(vec3 N, vec3 V, vec3 L, vec3 f0, float a) {
    vec3 H = normalize(V + L);
    float NoL = saturate(dot(N, L));
    float NoV = max(dot(N, V), 1.0e-3);
    a = max(a, 0.006); // the sun is a disc, not a point
    float s = distGGX(saturate(dot(N, H)), a) * visSmith(NoV, NoL, a) * NoL;
    return fresnel(dot(V, H), f0) * min(s, 90.0) * PI;
}
// split-sum fit
vec3 envBRDF(vec3 f0, float rough, float NoV) {
    vec4 r = rough * vec4(-1.0, -0.0275, -0.572, 0.022) + vec4(1.0, 0.0425, 1.04, -0.04);
    float a004 = min(r.x * r.x, exp2(-9.28 * NoV)) * r.x + r.y;
    vec2 ab = vec2(-1.04, 1.04) * a004 + r.zw;
    return f0 * ab.x + ab.y;
}
vec3 blockLight(float lm) {
    float x = saturate(lm);
    float c = pow(x, 3.2) * 1.5 + pow(x, 10.0) * 2.2 + x * 0.05;
    return pow(vec3(BLOCKLIGHT_R, BLOCKLIGHT_G, BLOCKLIGHT_B), vec3(1.25)) * c * 0.62 * BLOCKLIGHT_STRENGTH;
}
float skyLight(float lm) { return lm * lm * lm; }
vec3 minimumLight() { return vec3(0.0011, 0.0012, 0.0015) * CAVE_LIGHT + nightVision * vec3(0.16, 0.18, 0.20); }
float handLight(vec3 playerPos) {
#ifdef HANDLIGHT
    float lv = float(max(heldBlockLightValue, heldBlockLightValue2));
    float d = length(playerPos - eyeOffset());
    return saturate((lv - d * 1.15) / 15.0);
#else
    return 0.0;
#endif
}
