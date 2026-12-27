// The surface comes from a map of real wind waves (textures/water.png), layered at unrelated
// scales and angles. No sines crossing each other, so no lattice, and no loss of precision far from spawn

float waveSwell(vec2 p) {
    float t = frameTimeCounter;
    return textureLod(noisetex, p / 420.0 + t * 0.0016, 0.0).g * 0.6 + textureLod(noisetex, p.yx / 173.0 - t * 0.0021, 0.0).g * 0.4;
}
float waterPixel(float dist, float facing) { return dist * 2.2 / viewHeight / max(facing, 0.12); }

vec3 waterNormal(vec2 p, float dist, float facing) {
    float px = waterPixel(dist, facing);
    vec2 g = vec2(0.0);
    // px / tile * 512 = map texels under one screen pixel; layers finer than that fade out
    g += waveSlope(p, 47.0, 0.00, vec2(1.30, 0.55)) * 0.62 / (1.0 + sqr(px * 2.2));
    g += waveSlope(p, 29.0, 2.30, vec2(-0.85, 0.40)) * 0.42 / (1.0 + sqr(px * 3.4));
    g += waveSlope(p, 13.7, 0.74, vec2(0.62, -0.38)) * 0.46 / (1.0 + sqr(px * 7.0));
    g += waveSlope(p, 6.1, -0.93, vec2(-0.33, 0.41)) * 0.18 / (1.0 + sqr(px * 15.0));
    float amp = 0.165 * WATER_WAVES * mix(0.55, 1.45, waveSwell(p)) * (1.0 + rainStrength * 0.6);
    return normalize(vec3(-g.x * amp, 1.0, -g.y * amp));
}
// Up-facing directions sit in the middle of the packed range, where it is the most precise
vec2 encodeWaterNormal(vec3 n) { return encodeNormal(n.xzy); }
vec3 decodeWaterNormal(vec2 e) { return decodeNormal(e).xzy; }
