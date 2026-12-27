// Block cracks and enchantment glint, blended into the material colour
#include "/lib/common.glsl"
#ifdef VSH
out vec2 uv;
out vec4 tint;
void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    tint = gl_Color;
    gl_Position = gl_ProjectionMatrix * (gl_ModelViewMatrix * gl_Vertex);
    gl_Position.xy += vertexJitter(gl_ProjectionMatrix) * gl_Position.w;
}
#endif
#ifdef FSH
uniform sampler2D gtexture;
in vec2 uv;
in vec4 tint;
/* RENDERTARGETS: 1 */
layout(location = 0) out vec4 outColor;
void main() {
    vec4 c = texture(gtexture, uv);
#ifdef CRACKS
    if (c.a < 0.1) discard;
#else
    c *= tint;
    c.rgb *= 0.8;
#endif
    outColor = c;
}
#endif
