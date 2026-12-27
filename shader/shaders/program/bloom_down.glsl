#include "/lib/common.glsl"
#include "/lib/bloom.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
const bool colortex0MipmapEnabled = true;
uniform sampler2D colortex0;
/* RENDERTARGETS: 6 */
layout(location = 0) out vec4 outBloom;
void main() {
    vec3 c = vec3(0.0);
#ifdef BLOOM
    for (int i = 1; i <= BLOOM_LEVELS; i++) {
        vec4 t = bloomTile(i);
        vec2 p = (uv - t.xy) / t.zw;
        vec2 pad = 5.0 / (viewSize() * t.zw);
        if (any(lessThan(p, -pad)) || any(greaterThan(p, 1.0 + pad))) continue;
        float w = 0.0;
        vec2 px = 1.0 / (viewSize() * t.zw);
        for (int k = -4; k <= 4; k++) {
            float g = exp(-float(k * k) / 7.0);
            vec3 s = textureLod(colortex0, clamp(p + vec2(float(k) * px.x, 0.0), vec2(0.0), vec2(1.0)), float(i)).rgb;
            c += min(finite(s), vec3(60.0)) * g;
            w += g;
        }
        c /= w;
        break;
    }
#endif
    outBloom = vec4(c, 1.0);
}
#endif
