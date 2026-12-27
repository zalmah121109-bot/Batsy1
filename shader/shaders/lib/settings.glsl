// ===================== Options (editable from the Iris menu) =====================
#define SHADOWS // Real-time sun and moon shadows
#define SHADOW_SAMPLES 12 // [4 8 12 16 24 32]
#define SHADOW_SOFTNESS 1.0 // [0.0 0.5 0.75 1.0 1.5 2.0 3.0]
#define COLORED_SHADOWS // Stained glass tints light
#define CONTACT_SHADOWS // Tiny shadows at grass roots and block edges
#define CAUSTICS // Light patterns under water
#define CLOUD_SHADOWS

#define GI // Screen-space bounce light and ambient occlusion
#define GI_RAYS 2 // [1 2 3 4 6]
#define GI_STEPS 8 // [6 8 12 16]
#define GI_STRENGTH 1.0 // [0.0 0.5 0.75 1.0 1.5 2.0]
#define AO_STRENGTH 1.0 // [0.0 0.5 0.75 1.0 1.25 1.5]

#define SSR // Screen-space reflections
#define SSR_STEPS 24 // [12 16 24 32 48 64]
#define REFLECT_CLOUDS // Volumetric clouds in water reflections

#define CLOUDS // Volumetric clouds
#define CLOUD_STEPS 20 // [10 14 20 28 40]
#define CLOUD_COVERAGE 1.0 // [0.4 0.6 0.8 1.0 1.2 1.4 1.7]
#define CLOUD_HEIGHT 260 // [160 192 220 260 320 400 500]
#define CLOUD_DENSITY 1.0 // [0.5 0.75 1.0 1.5 2.0]

#define STORMS // Thunder brings sandstorms, blizzards and gales
#define VOLUMETRIC_LIGHT // Light shafts and mist
#define VL_STEPS 14 // [6 10 14 20 28]
#define SUN_RAYS // Glow that streams through leaves around the sun
#define VL_STRENGTH 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0 3.0]
#define FOG_DENSITY 1.0 // [0.0 0.25 0.5 1.0 1.5 2.0 3.0]

#define WATER_WAVES 1.0 // [0.0 0.25 0.5 0.75 1.0 1.5 2.0]
#define WATER_CLARITY 1.0 // [0.4 0.7 1.0 1.5 2.0 3.0]

#define WAVING_PLANTS
#define LEAF_GLOW 1.0 // [0.0 0.5 0.75 1.0 1.5 2.0]
#define FOLIAGE_VARIETY // Uneven colour and shading of leaves and grass
#define WAVE_SPEED 1.0 // [0.5 0.75 1.0 1.5 2.0]
#define AUTO_BUMP // Relief generated from block textures
#define BUMP_STRENGTH 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0]
#define PARALLAX 32 // [0 16 32 64]
#define PARALLAX_DEPTH 0.15 // [0.10 0.15 0.20 0.25 0.35]
#define PUDDLES

#define BLOCKLIGHT_R 1.00 // [0.20 0.40 0.60 0.80 1.00]
#define BLOCKLIGHT_G 0.55 // [0.20 0.30 0.40 0.47 0.55 0.65 0.80 1.00]
#define BLOCKLIGHT_B 0.24 // [0.05 0.10 0.17 0.24 0.35 0.50 0.75 1.00]
#define BLOCKLIGHT_STRENGTH 1.0 // [0.5 0.75 1.0 1.25 1.5 2.0]
//#define GLOWING_ORES // Ores shimmer in the dark
#define EMISSION_STRENGTH 1.0 // [0.0 0.5 0.75 1.0 1.5 2.0 3.0]
#define HANDLIGHT // Held torches light the surroundings
#define CAVE_LIGHT 1.0 // [0.0 0.5 1.0 2.0 4.0 8.0]
#define NIGHT_BRIGHTNESS 1.0 // [0.4 0.7 1.0 1.5 2.0 3.0]

#define AURORA 1 // [0 1 2]
#define METEORS 1 // [0 1 2 3]

#define TAA // Temporal anti-aliasing (softens effect noise)
#define SHARPENING 0.4 // [0.0 0.2 0.4 0.6 0.8 1.0]
#define BLOOM
#define BLOOM_STRENGTH 1.0 // [0.25 0.5 0.75 1.0 1.5 2.0 3.0]
//#define DOF // Depth of field
#define DOF_STRENGTH 1.0 // [0.5 1.0 1.5 2.0 3.0]
//#define MOTION_BLUR
#define MOTION_BLUR_STRENGTH 0.5 // [0.25 0.5 0.75 1.0]
#define TONEMAP 0 // [0 1]
#define EXPOSURE 1.0 // [0.5 0.6 0.7 0.8 0.9 1.0 1.1 1.25 1.5 2.0]
#define SATURATION 1.0 // [0.0 0.5 0.8 0.9 1.0 1.1 1.2 1.4]
#define CONTRAST 1.0 // [0.8 0.9 1.0 1.1 1.2 1.3]
#define VIGNETTE

// Iris lists a switch in the menu only when it sees a plain #ifdef for it
#ifdef SHADOWS
#endif
#ifdef COLORED_SHADOWS
#endif
#ifdef CONTACT_SHADOWS
#endif
#ifdef CAUSTICS
#endif
#ifdef SUN_RAYS
#endif
#ifdef GLOWING_ORES
#endif
#ifdef FOLIAGE_VARIETY
#endif
#ifdef CLOUD_SHADOWS
#endif
#ifdef GI
#endif
#ifdef SSR
#endif
#ifdef REFLECT_CLOUDS
#endif
#ifdef CLOUDS
#endif
#ifdef STORMS
#endif
#ifdef VOLUMETRIC_LIGHT
#endif
#ifdef WAVING_PLANTS
#endif
#ifdef AUTO_BUMP
#endif
#ifdef PUDDLES
#endif
#ifdef HANDLIGHT
#endif
#ifdef TAA
#endif
#ifdef BLOOM
#endif
#ifdef DOF
#endif
#ifdef MOTION_BLUR
#endif
#ifdef VIGNETTE
#endif

// ===================== Constants read by Iris =====================
const int shadowMapResolution = 2048; // [1024 1536 2048 3072 4096 6144 8192]
const float shadowDistance = 128.0; // [64.0 96.0 128.0 160.0 192.0 256.0 384.0]
const float shadowDistanceRenderMul = 1.0;
const float sunPathRotation = -35.0; // [-60.0 -50.0 -45.0 -40.0 -35.0 -30.0 -20.0 -10.0 0.0 10.0 20.0 30.0 35.0 40.0 45.0 50.0 60.0]
const float ambientOcclusionLevel = 1.0;
const float wetnessHalflife = 200.0;
const float drynessHalflife = 100.0;
const float eyeBrightnessHalflife = 4.0;
const float centerDepthHalflife = 1.0;
const int noiseTextureResolution = 256;

/*
const int colortex0Format = RGBA16F;
const int colortex1Format = RGBA8;
const int colortex2Format = RGBA16;
const int colortex3Format = RGBA8;
const int colortex4Format = RGBA16F;
const int colortex5Format = RGBA16F;
const int colortex6Format = RGBA16F;
const int colortex7Format = RGBA16F;
const int colortex8Format = RGBA16F;
const int colortex9Format = RGBA16F;
const int colortex10Format = RGBA16F;
const int colortex11Format = RGBA16F;
const int colortex12Format = RGBA16F;
const int colortex13Format = RGBA16F;
const int colortex14Format = R16F;
const bool colortex5Clear = false;
const bool colortex7Clear = false;
const bool colortex9Clear = false;
const bool colortex10Clear = false;
const bool colortex11Clear = false;
const bool colortex12Clear = false;
const bool colortex14Clear = false;
const vec4 colortex13ClearColor = vec4(0.0, 0.0, 0.0, 0.0);
const vec4 colortex8ClearColor = vec4(0.0, 0.0, 0.0, 0.0);
const bool shadowtex0Nearest = true;
const bool shadowtex1Nearest = true;
const vec4 shadowcolor0ClearColor = vec4(1.0, 1.0, 1.0, 1.0);
*/
