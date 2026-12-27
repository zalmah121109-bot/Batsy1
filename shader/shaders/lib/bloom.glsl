// Seven progressively smaller copies packed into one buffer
const int BLOOM_LEVELS = 7;
// column layout: level i starts where the previous ends
vec4 bloomTile(int i) { // offset, scale
    float s = exp2(-float(i + 1));
    float x = 0.0;
    for (int k = 1; k < i; k++) x += exp2(-float(k + 1)) + 0.012;
    return vec4(x, 0.0, s, s);
}
