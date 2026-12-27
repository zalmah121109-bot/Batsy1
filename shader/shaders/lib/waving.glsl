#define ID_PLANT 10001
#define ID_CROP 10002
#define ID_TALL_TOP 10003
#define ID_TALL_BOTTOM 10004
#define ID_LEAVES 10005
#define ID_VINES 10006

vec3 wavingOffset(int id, vec3 p, bool top, float sky) {
#ifdef WAVING_PLANTS
    float amp = 0.0;
    if (id == ID_PLANT) amp = top ? 0.115 : 0.0;
    else if (id == ID_CROP) amp = top ? 0.055 : 0.0;
    else if (id == ID_TALL_TOP) amp = top ? 0.17 : 0.09;
    else if (id == ID_TALL_BOTTOM) amp = top ? 0.09 : 0.0;
    else if (id == ID_LEAVES) amp = 0.048;
    else if (id == ID_VINES) amp = 0.028;
    if (amp == 0.0) return vec3(0.0);
    float t = frameTimeCounter * WAVE_SPEED;
    amp *= (0.12 + 0.88 * sky * sky) * (1.0 + rainStrength * 0.9);
    // gusts travel over the field
    float gust = 0.55 + 0.9 * textureLod(noisetex, (p.xz - vec2(3.2, 1.4) * t) / 190.0, 0.0).g;
    vec3 o;
    o.x = sin(t * 1.9 + p.x * 0.9 + p.z * 0.6 + p.y * 0.4) + 0.45 * sin(t * 4.3 + p.x * 2.1 + p.y);
    o.z = sin(t * 1.6 + p.z * 0.8 - p.x * 0.5 + p.y * 0.5) + 0.45 * sin(t * 3.7 + p.z * 2.3 + p.y);
    o.y = id == ID_LEAVES ? 0.6 * sin(t * 2.3 + p.x + p.z * 1.3) : 0.0;
    // quick flutter that rides on the gusts
    float fl = sin(t * 8.5 + p.x * 5.0 + p.z * 3.7) * 0.16 * gust;
    o.x += fl;
    o.z -= fl;
    o.x += 0.8;
    if (id == ID_LEAVES || id == ID_VINES) o.x -= 0.8;
    return o * amp * gust * 0.65;
#else
    return vec3(0.0);
#endif
}
