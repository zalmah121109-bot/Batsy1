#ifndef ID_PLANT
#define ID_PLANT 10001
#define ID_CROP 10002
#define ID_TALL_TOP 10003
#define ID_TALL_BOTTOM 10004
#define ID_LEAVES 10005
#define ID_VINES 10006
#endif
#define ID_WATER 10010
#define ID_ICE 10011
#define ID_GLASS 10012
#define ID_IRON 10020
#define ID_GOLD 10021
#define ID_COPPER 10022
#define ID_DARKMETAL 10023
#define ID_POLISHED 10030
#define ID_GEM 10031
#define ID_OBSIDIAN 10032
#define ID_BRICK 10033
#define ID_WOOD 10034
#define ID_SAND 10035
#define ID_SNOW 10036
#define ID_LAMP 10040
#define ID_TORCH 10041
#define ID_LAVA 10042
#define ID_FIRE 10043
#define ID_SOULTORCH 10044
#define ID_REDSTONE 10045
#define ID_AMETHYST 10046
#define ID_SCULK 10047
#define ID_FURNACE 10048
#define ID_PORTAL 10049
#define ID_MAGMA 10050
#define ID_ORE 10051

struct Material {
    float smoothness;
    float f0;
    float emission;
    float sss;
    float bump;
};
Material defaultMaterial() { return Material(0.10, 0.04, 0.0, 0.0, 1.0); }

// Material properties for vanilla textures, driven by block type and colour
Material blockMaterial(int id, vec3 c, vec2 tc, vec3 n) {
    Material m = defaultMaterial();
    float l = luminance(c);
    float hi = max(c.r, max(c.g, c.b));
    float lo = min(c.r, min(c.g, c.b));
    float sat = hi > 0.001 ? (hi - lo) / hi : 0.0;
    m.smoothness = 0.08 + 0.22 * sqrt(l);
    if (id < 10000) return m;
    if (id == ID_PLANT || id == ID_TALL_TOP || id == ID_TALL_BOTTOM || id == ID_CROP) {
        m.sss = 0.85; m.smoothness = 0.27; m.bump = 0.0;
    } else if (id == ID_LEAVES || id == ID_VINES) {
        m.sss = 0.80; m.smoothness = 0.27; m.bump = 0.5;
    } else if (id == ID_ICE) {
        m.smoothness = 0.80 + 0.08 * l; m.f0 = 0.03; m.sss = 0.25; m.bump = 0.15;
    } else if (id == ID_GLASS) {
        m.smoothness = 0.96; m.bump = 0.1;
    } else if (id == ID_IRON) {
        m.smoothness = 0.66 + 0.18 * l; m.f0 = 0.95; m.bump = 0.35;
    } else if (id == ID_GOLD) {
        m.smoothness = 0.74 + 0.14 * l; m.f0 = 0.95; m.bump = 0.35;
    } else if (id == ID_COPPER) {
        float fresh = smoothstep(0.0, 0.18, c.r - c.g);
        m.smoothness = mix(0.30, 0.68, fresh); m.f0 = mix(0.05, 0.95, step(0.35, fresh)); m.bump = 0.5;
    } else if (id == ID_DARKMETAL) {
        m.smoothness = 0.58 + 0.5 * l; m.f0 = 0.95; m.bump = 0.4;
    } else if (id == ID_POLISHED) {
        m.smoothness = 0.62 + 0.18 * sqrt(l); m.f0 = 0.05; m.bump = 0.30;
    } else if (id == ID_GEM) {
        m.smoothness = 0.80; m.f0 = 0.17; m.bump = 0.5; m.sss = 0.1;
    } else if (id == ID_OBSIDIAN) {
        m.smoothness = 0.84; m.f0 = 0.05; m.bump = 0.55;
    } else if (id == ID_BRICK) {
        m.smoothness = 0.18 + 0.25 * sqrt(l); m.bump = 1.3;
    } else if (id == ID_WOOD) {
        m.smoothness = 0.28 + 0.24 * sqrt(l); m.bump = 0.8;
    } else if (id == ID_SAND) {
        m.smoothness = 0.20; m.sss = 0.05; m.bump = 0.8;
    } else if (id == ID_SNOW) {
        m.smoothness = 0.38; m.sss = 0.40; m.bump = 0.8;
    } else if (id == ID_LAMP) {
        m.smoothness = 0.45; m.emission = 0.25 + 0.65 * sqr(l);
    } else if (id == ID_TORCH) {
        m.emission = smoothstep(0.30, 0.75, hi) * smoothstep(0.10, 0.45, c.r) * (l > 0.22 ? 0.95 : 0.35);
    } else if (id == ID_SOULTORCH) {
        m.emission = smoothstep(0.18, 0.55, c.b) * 0.8;
    } else if (id == ID_LAVA) {
        m.emission = 0.35 + 0.60 * sqr(saturate(l * 1.6)); m.smoothness = 0.2; m.bump = 0.0;
    } else if (id == ID_FIRE) {
        m.emission = 0.9; m.bump = 0.0;
    } else if (id == ID_REDSTONE) {
        m.emission = smoothstep(0.25, 0.75, c.r) * step(0.5, sat) * 0.55; m.smoothness = 0.35;
    } else if (id == ID_AMETHYST) {
        m.smoothness = 0.78; m.f0 = 0.09; m.emission = 0.05 * l; m.sss = 0.4; m.bump = 0.6;
    } else if (id == ID_SCULK) {
        m.emission = smoothstep(0.08, 0.35, c.b) * smoothstep(0.0, 0.1, c.b - c.r) * 0.35; m.smoothness = 0.45;
    } else if (id == ID_ORE) {
        float gem = smoothstep(0.22, 0.50, sat) * smoothstep(0.04, 0.25, hi);
        m.smoothness = mix(0.22, 0.75, gem); m.f0 = mix(0.04, 0.12, gem);
#ifdef GLOWING_ORES
        m.emission = gem * 0.22;
#endif
    } else if (id == ID_FURNACE) {
        m.emission = smoothstep(0.35, 0.8, c.r) * smoothstep(0.35, 0.7, sat) * 0.8; m.smoothness = 0.3;
    } else if (id == ID_PORTAL) {
        m.emission = 0.5; m.bump = 0.0;
    } else if (id == ID_MAGMA) {
        m.emission = smoothstep(0.12, 0.5, c.r) * smoothstep(0.4, 0.8, sat) * 0.5; m.bump = 1.4;
    }
    return m;
}
