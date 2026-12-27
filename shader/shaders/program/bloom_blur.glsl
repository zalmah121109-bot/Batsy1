#include "/lib/common.glsl"
#include "/lib/bloom.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
uniform sampler2D colortex6;
/* RENDERTARGETS: 6 */
layout(location = 0) out vec4 outBloom;
void main() {
    vec3 c = vec3(0.0);
#ifdef BLOOM
    for (int i = 1; i <= BLOOM_LEVELS; i++) {
        vec4 t = bloomTile(i);
        vec2 px = 1.0 / viewSize();
        vec2 pad = px * 5.0;
        if (any(lessThan(uv, t.xy - pad)) || any(greaterThan(uv, t.xy + t.zw + pad))) continue;
        float w = 0.0;
        for (int k = -4; k <= 4; k++) {
            float g = exp(-float(k * k) / 7.0);
            float y = clamp(uv.y + float(k) * px.y, t.y + px.y * 0.5, t.y + t.w - px.y * 0.5);
            c += textureLod(colortex6, vec2(uv.x, y), 0.0).rgb * g;
            w += g;
        }
        c /= w;
        break;
    }
#endif
    outBloom = vec4(c, 1.0);
}
#endif
