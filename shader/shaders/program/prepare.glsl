// Sky lookup table
#include "/lib/common.glsl"
#include "/lib/atmosphere.glsl"
#include "/lib/fullscreen.glsl"
#ifdef FSH
/* RENDERTARGETS: 7 */
layout(location = 0) out vec4 outSky;
void main() {
    vec3 d = skyDirFromUV(gl_FragCoord.xy / SKY_LUT);
    // below the horizon the haze continues, so distant chunks have something to fade into
    float below = saturate(-d.y);
    d = normalize(vec3(d.x, max(d.y, 0.004), d.z) + vec3(1.0e-6, 0.0, 0.0));
    vec3 c = atmosphere(d, sunDirection());
    outSky = vec4(finite(c * mix(1.0, 0.45, smoothstep(0.0, 0.7, below))), 1.0);
}
#endif
