// Depth of what the fog should end on. Faint smoke, mist and glass write depth too,
// but the air behind them is still seen through, so they must not cut the fog short.
float airDepth(vec2 q) {
    float a = textureLod(depthtex0, q, 0.0).r, b = textureLod(depthtex1, q, 0.0).r;
    if (a >= b) return a;
    return textureLod(colortex8, q, 0.0).a < 0.5 && textureLod(colortex13, q, 0.0).a < 0.5 ? b : a;
}
