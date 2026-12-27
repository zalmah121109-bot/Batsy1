// Eye adaptation, one pixel kept between frames
#include "/lib/common.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
const bool colortex0MipmapEnabled = true;
uniform sampler2D colortex0;
uniform sampler2D colortex11;
/* RENDERTARGETS: 11 */
layout(location = 0) out vec4 outExposure;
void main() {
    float lod = max(log2(viewHeight / 12.0), 0.0);
    float sum = 0.0;
    float w = 0.0;
    for (int y = 0; y < 8; y++) {
        for (int x = 0; x < 10; x++) {
            vec2 p = (vec2(x, y) + 0.5) / vec2(10.0, 8.0);
            float k = exp(-dot(p - 0.5, p - 0.5) * 3.5);
            float l = luminance(finite(textureLod(colortex0, p, lod).rgb));
            sum += log2(clamp(l, 1.0e-3, 40.0)) * k;
            w += k;
        }
    }
    float avg = exp2(sum / w);
    float target = 0.30 / pow(avg + 0.012, 0.74);
    target = clamp(target, 0.06, 5.5);
    float old = texelFetch(colortex11, ivec2(0), 0).r;
    if (!(old > 0.001 && old < 100.0)) old = target;
    float speed = target < old ? 2.6 : 1.1;
    outExposure = vec4(mix(old, target, 1.0 - exp(-frameTime * speed)), avg, 0.0, 1.0);
}
#endif
