// The sky is drawn by the lighting pass, so the vanilla version is skipped
#ifdef VSH
void main() { gl_Position = vec4(-10.0, -10.0, -10.0, 1.0); }
#endif
#ifdef FSH
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;
void main() { discard; outColor = vec4(0.0); }
#endif
