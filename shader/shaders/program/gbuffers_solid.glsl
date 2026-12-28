// Opaque geometry: writes material data, lighting happens later
// Variants: TERRAIN ENTITY HAND BLOCK BASIC EMISSIVE
#include "/lib/common.glsl"

#ifdef VSH
in vec4 mc_Entity;
in vec4 at_tangent;
in vec2 mc_midTexCoord;

out vec2 uv;
out vec2 lm;
out vec4 tint;
out vec3 playerPos;
out vec3 vNormal;
out vec4 vTangent;
flat out vec2 tileMid;
flat out vec2 tileHalf;
flat out int blockId;

#include "/lib/waving.glsl"

void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lm = saturate(((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy - 1.0 / 32.0) * 16.0 / 15.0);
    tint = gl_Color;
    vec4 view = gl_ModelViewMatrix * gl_Vertex;
    playerPos = viewToPlayer(view.xyz);
    vNormal = normalize(dirToWorld(gl_NormalMatrix * gl_Normal));
    vTangent = vec4(1.0, 0.0, 0.0, 1.0);
    tileMid = uv;
    tileHalf = vec2(0.0);
    blockId = 0;
#ifdef TERRAIN
    blockId = int(mc_Entity.x + 0.5);
    tileMid = mc_midTexCoord;
    tileHalf = abs(uv - mc_midTexCoord);
    playerPos += wavingOffset(blockId, playerPos + cameraPosition, uv.y < mc_midTexCoord.y, lm.y);
    view.xyz = playerToView(playerPos);
#endif
#if defined TERRAIN || defined ENTITY || defined BLOCK || defined HAND
    vec3 tg = gl_NormalMatrix * at_tangent.xyz;
    if (dot(tg, tg) > 1.0e-6) vTangent = vec4(normalize(dirToWorld(tg)), at_tangent.w < 0.0 ? -1.0 : 1.0);
#endif
#ifdef BASIC
    // same line thickness handling as the vanilla transform
    gl_Position = ftransform();
#else
    gl_Position = gl_ProjectionMatrix * view;
#endif
    gl_Position.xy += vertexJitter(gl_ProjectionMatrix) * gl_Position.w;
}
#endif

#ifdef FSH
uniform sampler2D gtexture;
uniform sampler2D normals;
uniform sampler2D specular;
uniform vec4 entityColor;
uniform int entityId;
uniform int blockEntityId;
uniform int currentRenderedItemId;

in vec2 uv;
in vec2 lm;
in vec4 tint;
in vec3 playerPos;
in vec3 vNormal;
in vec4 vTangent;
flat in vec2 tileMid;
flat in vec2 tileHalf;
flat in int blockId;

/* RENDERTARGETS: 1,2,3 */
layout(location = 0) out vec4 outAlbedo;
layout(location = 1) out vec4 outNormal;
layout(location = 2) out vec4 outMaterial;

#include "/lib/materials.glsl"

#ifdef TERRAIN
float texHeight(vec2 c, vec2 dx, vec2 dy) {
    vec2 lim = max(tileHalf * 0.999, vec2(1.0e-6));
    c = tileMid + clamp(c - tileMid, -lim, lim);
    vec4 t = textureGrad(gtexture, c, dx, dy);
    return luminance(t.rgb) * t.a;
}
#endif

void main() {
    vec2 tc = uv;
    vec3 N = normalize(vNormal);
    if (!gl_FrontFacing) N = -N;
    vec3 geoN = N;
#ifdef BASIC
    vec4 col = tint;
#else
    vec2 dx = dFdx(uv);
    vec2 dy = dFdy(uv);
    vec3 T = normalize(vTangent.xyz - N * dot(vTangent.xyz, N) + vec3(1.0e-5, 0.0, 0.0));
    vec3 B = cross(T, N) * vTangent.w;
  #if defined TERRAIN && PARALLAX > 0
    if (tileHalf.x > 0.0 && blockId != ID_PLANT && blockId != ID_TALL_TOP && blockId != ID_TALL_BOTTOM && blockId != ID_CROP) {
        float dist = length(playerPos);
        float fadeP = 1.0 - smoothstep(18.0, 30.0, dist);
        float h0 = textureGrad(normals, tc, dx, dy).a;
        if (fadeP > 0.0 && h0 > 0.002 && h0 < 0.998) {
            vec3 V = normalize(eyeOffset() - playerPos);
            vec3 vt = vec3(dot(V, T), dot(V, B), dot(V, N));
            vec2 stepUV = -vt.xy / max(vt.z, 0.15) * PARALLAX_DEPTH * fadeP * tileHalf * 2.0 / float(PARALLAX);
            float layer = 1.0;
            vec2 q = tc;
            for (int i = 0; i < PARALLAX; i++) {
                vec2 r = tileMid + (fract((q - tileMid) / (tileHalf * 2.0) + 0.5) - 0.5) * tileHalf * 2.0;
                if (textureGrad(normals, r, dx, dy).a >= layer) break;
                q += stepUV;
                layer -= 1.0 / float(PARALLAX);
            }
            tc = tileMid + (fract((q - tileMid) / (tileHalf * 2.0) + 0.5) - 0.5) * tileHalf * 2.0;
        }
    }
  #endif
    vec4 tex = textureGrad(gtexture, tc, dx, dy);
    vec4 col = tex * vec4(tint.rgb, 1.0);
  #ifndef TERRAIN
    col.a *= tint.a;
  #endif
  #ifdef ENTITY
    col.rgb = mix(col.rgb, entityColor.rgb, entityColor.a);
  #endif
    if (col.a < 0.1) discard;
    #ifdef EMISSIVE
    if (max(col.r, max(col.g, col.b)) < 0.03) discard; // glow layers are additive in vanilla: black means nothing
    #endif
  #ifndef TERRAIN
    // translucent parts of entities become a dither pattern that TAA blends
    if (col.a < 0.95 && col.a < ditherAt(gl_FragCoord.xy, 5)) discard;
  #endif
#endif
    Material m = defaultMaterial();
    vec3 lin = toLinear(col.rgb);

#ifdef TERRAIN
    m = blockMaterial(blockId, lin, tc, geoN);
    bool plant = blockId == ID_PLANT || blockId == ID_TALL_TOP || blockId == ID_TALL_BOTTOM || blockId == ID_CROP;
    float rootAO = 1.0;
    if (plant) {
        N = normalize(mix(N, vec3(0.0, 1.0, 0.0), 0.80));
        geoN = vec3(0.0, 1.0, 0.0);
        if (blockId != ID_TALL_TOP && tileHalf.y > 0.0) {
            float up = saturate((tileMid.y + tileHalf.y - tc.y) / (2.0 * tileHalf.y));
            rootAO = mix(0.60, 1.0, smoothstep(0.0, 0.65, up));
            m.sss *= mix(0.55, 1.0, up);
        }
    }
  #ifdef FOLIAGE_VARIETY
    if (plant || blockId == ID_LEAVES || blockId == ID_VINES) {
        vec3 fw = playerPos + cameraPosition;
        float hueN = noise3D(fw * 0.13);
        float fine = noise3D(fw * 0.9 + 17.0);
        lin *= mix(vec3(0.86, 0.94, 0.80), vec3(1.16, 1.04, 0.82), hueN) * mix(0.84, 1.14, fine);
        if (!plant) {
            // every texel is a leaf that faces its own way
            vec2 cell = floor(tc * vec2(textureSize(gtexture, 0)));
            vec3 cw = floor(fw - geoN * 0.5);
            vec3 r = vec3(hash13(vec3(cell, cw.x + cw.z)), hash13(vec3(cell.yx, cw.y + 5.0)), hash13(vec3(cell, cw.z - cw.y + 9.0))) - 0.5;
            float k = 1.0 - smoothstep(24.0, 72.0, length(playerPos));
            if (tileHalf.x * float(textureSize(gtexture, 0).x) > 12.0) k *= 0.15; // detailed packs draw their own leaves
            N = normalize(N + r * 1.5 * k + vec3(0.0, 0.25, 0.0));
            lin *= 1.0 + r.x * 0.34 * k;
        }
    }
  #endif
#endif
#ifdef BLOCK
    if (blockEntityId >= 10000) m = blockMaterial(blockEntityId, lin, tc, geoN);
#endif
#if defined ENTITY || defined HAND
    if (currentRenderedItemId >= 10000) m = blockMaterial(currentRenderedItemId, lin, tc, geoN);
#endif
#ifdef EMISSIVE
    m.emission = 0.85;
#endif

#if !defined BASIC && !defined EMISSIVE
    // resource pack PBR (labPBR layout)
    vec4 nt = textureGrad(normals, tc, dx, dy);
    vec4 st = textureGrad(specular, tc, dx, dy);
    vec2 nxy = nt.xy * 2.0 - 1.0;
    // packs mark their maps with occlusion or height below 1, so flat spots are not mistaken for "no map"
    bool hasNormal = nt.x + nt.y > 0.01 && (dot(nxy, nxy) > 0.0004 || nt.b < 0.999 || nt.a < 0.999);
    if (hasNormal) {
        vec3 tn = vec3(nxy, sqrt(max(0.0, 1.0 - dot(nxy, nxy))));
        N = normalize(T * tn.x + B * tn.y + N * max(tn.z, 0.05));
        if (nt.b > 0.01) lin *= mix(1.0, nt.b, 0.45);
    }
  #if defined TERRAIN && defined AUTO_BUMP
    else if (!plant && blockId != ID_LEAVES && tileHalf.x > 0.0) {
        vec2 res = vec2(textureSize(gtexture, 0));
        vec2 texel = 1.0 / res;
        float lod = max(length(dx * res), length(dy * res));
        float k = 1.0 - smoothstep(0.25, 0.9, lod);
        if (k > 0.0) {
            vec2 o = texel * max(0.16, lod * 0.5);
            float hx = texHeight(tc - vec2(o.x, 0.0), dx, dy) - texHeight(tc + vec2(o.x, 0.0), dx, dy);
            float hy = texHeight(tc - vec2(0.0, o.y), dx, dy) - texHeight(tc + vec2(0.0, o.y), dx, dy);
            vec2 g = clamp(vec2(hx, hy) * 3.2 * BUMP_STRENGTH, -1.1, 1.1) * k * m.bump;
            N = normalize(N + T * g.x + B * g.y);
        }
    }
  #endif
    if (st.r + st.g + st.b > 0.004 && blockId != ID_WATER) {
        m.smoothness = st.r;
        m.f0 = max(st.g, 0.02);
        if (st.b > 0.2525) m.sss = max(m.sss, (st.b - 0.2525) / 0.7475);
        if (st.a < 0.998) m.emission = max(m.emission * 0.3, st.a);
    }
#endif

#if defined TERRAIN && defined PUDDLES
    if (wetness > 0.01 && !plant && blockId != ID_LAVA && blockId != ID_FIRE) {
        vec3 wp = playerPos + cameraPosition;
        float open = smoothstep(0.90, 0.96, lm.y) * wetness * (1.0 - max(zubrDry, zubrCold)); // sand storms and snow do not wet the ground
        float n = textureLod(noisetex, wp.xz / 62.0, 0.0).g * 0.7 + textureLod(noisetex, wp.zx / 19.0, 0.0).g * 0.3;
        float up = smoothstep(0.7, 0.95, geoN.y);
        float puddle = up * smoothstep(0.47, 0.60, n) * open;
        float damp = open * (0.35 + 0.65 * up);
        lin *= mix(1.0, 0.62, damp * (1.0 - m.smoothness));
        m.smoothness = mix(max(m.smoothness, 0.50 * damp), 0.97, puddle);
        m.f0 = max(m.f0, 0.02);
        float d = length(playerPos);
        vec3 pn = geoN;
        if (puddle > 0.01 && d < 40.0) {
            // raindrop rings
            vec2 cell = floor(wp.xz * 2.2);
            vec2 f = fract(wp.xz * 2.2) - 0.5;
            vec2 rnd = texelFetch(noisetex, ivec2(cell) & 255, 0).ba;
            f -= (rnd - 0.5) * 0.5;
            float ph = fract(frameTimeCounter * 1.4 + rnd.x * 7.0);
            float r = length(f);
            float ring = sin((r - ph * 0.45) * 48.0) * exp(-abs(r - ph * 0.45) * 26.0) * (1.0 - ph);
            pn = normalize(pn + vec3(f.x, 0.0, f.y) / max(r, 0.02) * ring * 0.30 * rainStrength);
        }
        N = normalize(mix(N, pn, puddle));
    }
#endif

    float id = 0.0;
#ifdef HAND
    id = 1.0;
#endif
#ifdef BASIC
    id = 3.0;
    N = vec3(0.0, 1.0, 0.0);
    geoN = N;
#endif
    vec3 alb = toGamma(lin);
#ifdef TERRAIN
    alb *= rootAO;
    alb *= mix(1.0, tint.a, 0.45); // baked corner occlusion
#endif
    outAlbedo = vec4(alb, 1.0 - id / 255.0); // alpha stays near 1 so alpha tests never reject it
    outNormal = vec4(encodeNormal(N), pack2x8(lm), pack2x8(encodeNormal(geoN)));
    outMaterial = vec4(m.smoothness, m.f0, m.emission, m.sss);
}
#endif
