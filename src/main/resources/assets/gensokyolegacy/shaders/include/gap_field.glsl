uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;

uniform mat4 ProjMat;
uniform float GameTime;
uniform int GapLayers;

const float TAU = 6.28318530718;
const vec3 GAP_GLOW = vec3(0.20, 0.10, 0.42);

float hash11(float n) {
    return fract(sin(n * 12.9898) * 43758.5453);
}

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

// One frame of the gap particle. The four frames are the four particle sprites.
vec4 gapSprite(float frame, vec2 uv) {
    if (frame < 0.5) return texture(Sampler0, uv);
    if (frame < 1.5) return texture(Sampler1, uv);
    if (frame < 2.5) return texture(Sampler2, uv);
    return texture(Sampler3, uv);
}

/**
 * The field of floating gaps, addressed in screen space by the projected coordinates, so it stays put
 * while the quad it shows through moves: an endless space at an unreachable distance.
 */
vec3 gapField(vec4 texProj, float seed) {
    vec2 screen = texProj.xy / texProj.w;
    // square the units, so a gap sprite keeps its 1:2 aspect at any resolution
    float aspect = ProjMat[1][1] / ProjMat[0][0];
    vec2 p = vec2(screen.x, screen.y / aspect);

    vec3 sum = vec3(0.0);
    for (int i = 0; i < GapLayers; i++) {
        float fi = float(i);
        // golden-ratio bunching of cell size and opacity, so the layers read as distances
        float r1 = fract(fi * 0.6180339887 + seed * 0.37);
        float r2 = hash11(fi * 1.37 + seed * 11.0 + 5.0);
        float cellSize = mix(0.150, 0.750, r1 * r1);
        float weight = mix(0.90, 0.35, r1);

        // the layer's own grid of gaps, turned and drifting so no two layers line up
        float layer = r2 * TAU;
        float lc = cos(layer);
        float ls = sin(layer);
        vec2 turned = vec2(p.x * lc - p.y * ls, p.x * ls + p.y * lc);
        vec2 grid = turned / cellSize + vec2(GameTime * 90.0, GameTime * 140.0) * (0.4 + r2);
        vec2 cell = floor(grid);
        vec2 f = fract(grid) - 0.5;

        // per gap: a size, a tilt and a phase of the open/close cycle
        float h1 = hash12(cell + fi * 37.0 + seed * 7.0);
        float h2 = hash12(cell.yx * 1.7 + fi * 11.0 + seed * 3.0);
        float size = mix(0.55, 0.95, h2);
        float ang = (h2 - 0.5) * 1.2;
        float ca = cos(ang);
        float sa = sin(ang);
        vec2 q = vec2(f.x * ca - f.y * sa, f.x * sa + f.y * ca);
        q += (vec2(h1, h2) - 0.5) * 0.5 * (1.0 - size);
        vec2 suv = q / vec2(0.5 * size, size) + 0.5;
        if (suv.x <= 0.0 || suv.x >= 1.0 || suv.y <= 0.0 || suv.y >= 1.0) {
            continue;
        }

        // the particle sequence opens and closes; 1000 cycles a day is the particle's 24 ticks
        float life = fract(GameTime * 1000.0 + h1);
        float frame = 3.0 * (1.0 - abs(life * 2.0 - 1.0));
        float frame0 = floor(frame);
        float mixFrame = frame - frame0;
        vec4 sprite = gapSprite(frame0, suv);
        if (mixFrame > 0.0 && frame0 < 3.0) {
            sprite = mix(sprite, gapSprite(frame0 + 1.0, suv), mixFrame);
        }

        // the sprite body is the same colour as the backdrop, so lift it into a glow
        vec3 tint = GAP_GLOW * 0.45 + sprite.rgb;
        sum += tint * sprite.a * weight;
    }
    return sum;
}
