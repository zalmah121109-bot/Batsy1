// Shared vertex stage of the full-screen passes; light colours are computed once per frame here
#ifdef VSH
out vec2 uv;
#ifdef LIGHT_VARYINGS
flat out vec3 lightCol;
flat out vec3 lightDirW;
flat out vec3 sunDirW;
flat out vec3 ambUp;
flat out vec3 ambSide;
flat out vec3 ambDown;
#endif
void main() {
    gl_Position = ftransform();
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
#ifdef LIGHT_VARYINGS
    lightDirW = lightDirection();
    sunDirW = sunDirection();
#ifdef WORLD_OVERWORLD
    lightCol = directLight(lightDirW, sunDirW);
#elif defined WORLD_END
    lightDirW = normalize(vec3(0.45, 0.75, 0.3));
    lightCol = vec3(0.16, 0.11, 0.22);
#else
    lightCol = vec3(0.0);
#endif
    Ambient a = makeAmbient(lightCol, lightDirW);
    ambUp = a.up; ambSide = a.side; ambDown = a.down;
#endif
}
#endif
#ifdef FSH
in vec2 uv;
#ifdef LIGHT_VARYINGS
flat in vec3 lightCol;
flat in vec3 lightDirW;
flat in vec3 sunDirW;
flat in vec3 ambUp;
flat in vec3 ambSide;
flat in vec3 ambDown;
Ambient ambient() { return Ambient(ambUp, ambSide, ambDown); }
#endif
#endif
