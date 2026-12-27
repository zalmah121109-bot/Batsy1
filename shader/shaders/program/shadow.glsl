#include "/lib/common.glsl"
#include "/lib/shadows.glsl"
#ifdef VSH
in vec4 mc_Entity;
in vec2 mc_midTexCoord;
out vec2 uv;
out vec4 tint;
flat out int blockId;
#include "/lib/waving.glsl"
void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    float sky = saturate((gl_TextureMatrix[1] * gl_MultiTexCoord1).y);
    tint = gl_Color;
    blockId = int(mc_Entity.x + 0.5);
    vec4 v = gl_ModelViewMatrix * gl_Vertex;
    if (blockId >= 10001 && blockId <= 10006) {
        vec3 p = (shadowModelViewInverse * v).xyz;
        p += wavingOffset(blockId, p + cameraPosition, uv.y < mc_midTexCoord.y, sky);
        v = shadowModelView * vec4(p, 1.0);
    }
    gl_Position = gl_ProjectionMatrix * v;
    gl_Position.xyz = warpShadow(gl_Position.xyz);
}
#endif
#ifdef FSH
uniform sampler2D gtexture;
in vec2 uv;
in vec4 tint;
flat in int blockId;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;
void main() {
    if (blockId == 10010) { outColor = vec4(1.0, 1.0, 1.0, 0.3); return; }
    vec4 c = texture(gtexture, uv);
    c.rgb *= tint.rgb;
    if (c.a < 0.1) discard;
    vec3 t = toLinear(c.rgb);
    // saturated tint that gets stronger with opacity
    t = mix(vec3(1.0), t / max(max(t.r, max(t.g, t.b)), 0.05) * mix(1.0, 0.75, c.a), sqrt(c.a));
    outColor = vec4(t, 1.0);
}
#endif
