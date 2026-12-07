#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;

uniform float GameTime;
uniform int GapLayers;

in vec2 texCoord;
in float seed;

out vec4 fragColor;

const float TAU = 6.28318530718;
const vec3 GAP_GLOW = vec3(0.20, 0.10, 0.42);

float hash(float n) {
    return fract(sin(n * 12.9898) * 43758.5453);
}

// One frame of the gap particle. The four frames are the four particle sprites.
vec4 gapSprite(float frame, vec2 uv) {
    if (frame < 0.5) return texture(Sampler0, uv);
    if (frame < 1.5) return texture(Sampler1, uv);
    if (frame < 2.5) return texture(Sampler2, uv);
    return texture(Sampler3, uv);
}

void main() {
    // the rim art leaves an oval hole, and the gaps stay inside it
    vec2 hole = vec2((texCoord.x - 0.49) / 0.20, (texCoord.y - 0.50) / 0.30);
    float mask = 1.0 - smoothstep(0.70, 1.0, length(hole));
    if (mask <= 0.0) {
        fragColor = vec4(0.0);
        return;
    }

    // block space: the quad is one block wide and two blocks tall
    vec2 p = vec2(texCoord.x, texCoord.y * 2.0);
    // one gap per cell of a jittered grid, so no part of the hole is left empty
    float cols = ceil(sqrt(float(GapLayers) * 0.5));
    float rows = ceil(float(GapLayers) / cols);
    vec3 sum = vec3(0.0);

    for (int i = 0; i < GapLayers; i++) {
        float fi = float(i);
        vec2 cellPos = vec2(mod(fi, cols), floor(fi / cols));
        float jx = hash(fi * 3.17 + seed * 11.0);
        float jy = hash(fi * 7.31 + seed * 13.0 + 5.0);
        // golden-ratio brightness, plus a phase for the drift and the breathing
        float r1 = fract(fi * 0.6180339887 + seed);
        float r3 = hash(fi + 23.0 + seed * 37.0);
        // every fifth layer is a wide, dim backdrop that keeps the hole filled
        float haze = step(mod(fi, 5.0), 0.5);
        float size = mix(mix(0.14, 0.30, jy), mix(0.34, 0.60, jy), haze);
        float weight = mix(mix(0.50, 0.85, r1), 0.14, haze);

        // drift in the plane, looped over the in-game day so the motion has no seam
        vec2 center = vec2(0.5, 1.0)
            + (vec2(cellPos.x + jx, cellPos.y + jy) / vec2(cols, rows) - 0.5) * vec2(0.62, 1.35)
            + vec2(sin(TAU * (GameTime * 11.0 + r3)), cos(TAU * (GameTime * 7.0 + r1))) * vec2(0.04, 0.08);
        float angle = 0.35 * sin(TAU * (GameTime * 3.0 + r1));

        // the particle sequence opens and closes; 1000 cycles a day is the particle's 24 ticks
        float life = fract(GameTime * 1000.0 + r3);
        float frame = 3.0 * (1.0 - abs(life * 2.0 - 1.0));
        float frame0 = floor(frame);
        float blend = frame - frame0;

        vec2 q = p - center;
        float ca = cos(angle);
        float sa = sin(angle);
        q = vec2(q.x * ca - q.y * sa, q.x * sa + q.y * ca);
        vec2 suv = vec2(q.x / size, q.y / (2.0 * size)) + 0.5;
        if (suv.x <= 0.0 || suv.x >= 1.0 || suv.y <= 0.0 || suv.y >= 1.0) {
            continue;
        }

        vec4 sprite = gapSprite(frame0, suv);
        if (blend > 0.0 && frame0 < 3.0) {
            sprite = mix(sprite, gapSprite(frame0 + 1.0, suv), blend);
        }

        // the sprite body is the same colour as the backdrop, so lift it into a glow
        vec3 tint = GAP_GLOW * 0.45 + sprite.rgb * 1.00;
        sum += tint * sprite.a * weight * mask;
    }

    fragColor = vec4(sum, 1.0);
}
