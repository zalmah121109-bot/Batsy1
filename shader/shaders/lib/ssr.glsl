// Marches a view-space ray through a depth buffer. Returns uv in xy, 1 in z on hit.
vec3 traceScreen(sampler2D depthTex, vec3 vpos, vec3 vdir, float dither, int steps) {
    vec3 a = viewToScreen(vpos);
    float maxT = vdir.z > 0.0 ? min(-vpos.z * 0.95 / max(vdir.z, 1.0e-4), far) : far;
    vec3 b = viewToScreen(vpos + vdir * maxT);
    vec3 d = b - a;
    // clip to the screen
    vec2 lim = mix((vec2(0.0) - a.xy) / d.xy, (vec2(1.0) - a.xy) / d.xy, step(vec2(0.0), d.xy));
    float tEnd = min(1.0, min(abs(lim.x), abs(lim.y)));
    float prev = 0.0;
    for (int i = 0; i < steps; i++) {
        float x = (float(i) + 0.3 + 0.7 * dither) / float(steps);
        float t = tEnd * x * x;
        vec3 p = a + d * t;
        float z = textureLod(depthTex, p.xy, 0.0).r;
        if (z < p.z && z > HAND_Z && z < 1.0) {
            float lo = prev;
            float hi = t;
            for (int k = 0; k < 5; k++) {
                float m = 0.5 * (lo + hi);
                vec3 q = a + d * m;
                if (textureLod(depthTex, q.xy, 0.0).r < q.z) hi = m; else lo = m;
            }
            vec3 q = a + d * hi;
            float zq = textureLod(depthTex, q.xy, 0.0).r;
            float vz = -screenToView(q.xy, zq).z;
            float rz = -screenToView(q.xy, q.z).z;
            float step3 = -screenToView(a.xy + d.xy * lo, a.z + d.z * lo).z;
            if (rz - vz < 0.35 + abs(rz - step3) * 1.5 + rz * 0.012) return vec3(q.xy, 1.0);
        }
        prev = t;
    }
    return vec3(0.0);
}
float screenEdgeFade(vec2 uv) {
    vec2 e = smoothstep(vec2(0.0), vec2(0.06), uv) * smoothstep(vec2(0.0), vec2(0.06), 1.0 - uv);
    return e.x * e.y;
}
