uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;
uniform sampler2D Sampler4;

uniform float GameTime;
uniform int GapLayers;
uniform float GapDensity;

const vec3 GAP_GLOW = vec3(0.20, 0.10, 0.42);

float hash11(float n) {
    return fract(sin(n * 12.9898) * 43758.5453);
}

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float hash13(vec3 p) {
    vec3 p3 = fract(p * 0.1031);
    p3 += dot(p3, p3.zyx + 31.32);
    return fract((p3.x + p3.y) * p3.z);
}

// Rodrigues rotation, used to drift a shell layer without a pole.
vec3 rotateAxis(vec3 v, vec3 axis, float ang) {
    float c = cos(ang);
    return v * c + cross(axis, v) * sin(ang) + axis * dot(axis, v) * (1.0 - c);
}

// One frame of the eye animation. Frame 0 is closed, frame 4 fully open.
vec4 gapSprite(float frame, vec2 uv) {
    if (frame < 0.5) return texture(Sampler0, uv);
    if (frame < 1.5) return texture(Sampler1, uv);
    if (frame < 2.5) return texture(Sampler2, uv);
    if (frame < 3.5) return texture(Sampler3, uv);
    return texture(Sampler4, uv);
}

// 0 closed, 1-3 opening, 4 fully open. Frame 4 is held for three quarters of the cycle, and the
// remaining eighth each side walks 0-1-2-3-4 so the open state really is 75% of the time.
float gapFrame(float life) {
    return life < 0.125 ? life / 0.125 * 4.0
            : life < 0.875 ? 4.0
            : (1.0 - life) / 0.125 * 4.0;
}

/**
 * The field of floating gaps over a square of the surface it is drawn on: each layer is a grid of gap
 * sprites, each of them jittered, tilted and breathing on its own phase.
 */
vec3 gapField(vec2 p, float seed) {
    vec3 field = vec3(0.0);
    float nearest = -1.0;
    for (int i = 0; i < GapLayers; i++) {
        float fi = float(i);
        // golden-ratio bunching of cell size and opacity, so the layers read as distances
        float r1 = fract(fi * 0.6180339887 + seed * 0.37);
        float r2 = hash11(fi * 1.37 + seed * 11.0 + 5.0);
        float cellSize = mix(0.025, 0.150, r1 * r1);
        float weight = mix(0.30, 1.0, r1);

        // the layer's own grid of gaps, turned and drifting so no two layers line up
        float layer = r2 * 6.28318530718;
        float lc = cos(layer);
        float ls = sin(layer);
        vec2 turned = vec2(p.x * lc - p.y * ls, p.x * ls + p.y * lc);
        vec2 grid = turned / cellSize + vec2(GameTime * 30.0, GameTime * 45.0) * (0.4 + r2);
        vec2 cell = floor(grid);
        vec2 f = fract(grid) - 0.5;

        // per gap: whether it is there at all, its size, its tilt, and its phase of the open/close cycle;
        // most cells stay empty, so the void shows between the gaps instead of a wall of sprites
        float h1 = hash12(cell + fi * 37.0 + seed * 7.0);
        float h2 = hash12(cell.yx * 1.7 + fi * 11.0 + seed * 3.0);
        if (fract(h1 * 7.31 + h2 * 3.17) > GapDensity * mix(0.6, 1.0, r1)) {
            continue;
        }
        float size = mix(0.45, 0.78, h2);
        float dim = mix(0.35, 1.0, (size - 0.45) / 0.33);
        float ang = (h2 - 0.5) * 1.2;
        float ca = cos(ang);
        float sa = sin(ang);
        vec2 q = vec2(f.x * ca - f.y * sa, f.x * sa + f.y * ca);
        q += (vec2(h1, h2) - 0.5) * 0.5 * (1.0 - size);
        vec2 suv = q / vec2(17.0 / 32.0 * size, size) + 0.5;
        if (suv.x <= 0.0 || suv.x >= 1.0 || suv.y <= 0.0 || suv.y >= 1.0) {
            continue;
        }
        vec4 sprite = gapSprite(floor(gapFrame(fract(GameTime * 500.0 + h1))), suv);
        // cutout: an eye pixel is either fully drawn or gone
        if (sprite.a < 0.5) {
            continue;
        }
        // opaque: the nearest eye replaces whatever is behind it, so overlaps do not add
        float near = cellSize * size;
        if (near <= nearest) {
            continue;
        }

        // the eye's dark centre would sink into the backdrop, so lift it into a glow
        vec3 tint = GAP_GLOW * 0.45 + sprite.rgb;
        field = tint * dim * weight;
        nearest = near;
    }
    return field;
}

/**
 * The same field as a shell around the eye, addressed by view direction: each layer is a grid of cells
 * on a sphere, each cell holding one sprite that faces the eye.
 *
 * @see "doc/design/item/gap_portal.md"
 */
vec3 gapFieldDir(vec3 dir, float seed) {
    vec3 field = vec3(0.0);
    float nearest = -1.0;
    for (int i = 0; i < GapLayers; i++) {
        float fi = float(i);
        float r1 = fract(fi * 0.6180339887 + seed * 0.37);
        float r2 = hash11(fi * 1.37 + seed * 11.0 + 5.0);
        float cellSize = mix(4.5, 12.0, r1 * r1);
        float weight = mix(1.0, 0.30, r1);

        // the layer turns about its own axis, so the shell drifts as a whole without a pole
        vec3 axis = normalize(vec3(hash11(fi * 2.71 + seed),
                hash11(fi * 5.13 + seed * 3.0), hash11(fi * 9.37 + seed * 7.0)) * 2.0 - 1.0);
        vec3 d = rotateAxis(dir, axis, GameTime * (6.0 + r2 * 9.0) + r2 * 6.28318530718);

        vec3 cell = floor(d * cellSize);
        vec2 centre = vec2(hash13(cell + fi * 17.0 + seed * 5.0),
                hash13(cell.yzx + fi * 29.0 + seed * 9.0));
        float h3 = hash13(cell.zxy * 1.7 + fi * 43.0 + seed * 13.0);
        if (fract(centre.x * 7.31 + centre.y * 3.17) > GapDensity * mix(0.6, 1.0, r1)) {
            continue;
        }

        // the cell's sphere slice has an inscribed radius of sqrt(0.25 - off^2) around the cell centre,
        // so a gap is shrunk to it; a cell with no room is left empty instead of being cut by a neighbour
        float off = cellSize - length(cell + 0.5);
        float fit = sqrt(max(0.25 - off * off, 0.0));
        float size = min(mix(0.38, 0.68, centre.y), fit * 2.0);
        if (size < 0.30) {
            continue;
        }

        // the gap sits on the shell facing the eye; its jitter only uses the room the sprite leaves
        float room = fit - 0.5 * size;
        vec3 c = normalize(cell + 0.5 + (vec3(centre, h3) - 0.5) * 0.5 * room);
        vec3 t = normalize(cross(c, abs(c.y) < 0.9 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0)));
        vec3 b = cross(c, t);
        vec2 q = vec2(dot(d, t), dot(d, b)) * cellSize / dot(d, c);
        float ang = (h3 - 0.5) * 1.2;
        float ca = cos(ang);
        float sa = sin(ang);
        q = vec2(q.x * ca - q.y * sa, q.x * sa + q.y * ca);
        vec2 suv = q / vec2(17.0 / 32.0 * size, size) + 0.5;
        if (suv.x <= 0.0 || suv.x >= 1.0 || suv.y <= 0.0 || suv.y >= 1.0) {
            continue;
        }
        vec4 sprite = gapSprite(floor(gapFrame(fract(GameTime * 500.0 + centre.x))), suv);
        // cutout: an eye pixel is either fully drawn or gone
        if (sprite.a < 0.5) {
            continue;
        }
        // opaque: the nearest eye replaces whatever is behind it, so overlaps do not add
        float near = size / cellSize;
        if (near <= nearest) {
            continue;
        }

        float dim = mix(0.35, 1.0, clamp((size - 0.38) / 0.30, 0.0, 1.0));
        field = (GAP_GLOW * 0.45 + sprite.rgb) * dim * weight;
        nearest = near;
    }
    return field;
}
