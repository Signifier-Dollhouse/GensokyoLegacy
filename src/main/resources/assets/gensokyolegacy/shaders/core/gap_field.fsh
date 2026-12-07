#version 150

#moj_import <gensokyolegacy:gap_field.glsl>

in vec3 viewDir;
in float seed;

out vec4 fragColor;

/**
 * The direction wrapped onto one of the six faces of a cube, and the face's own patch of the grid.
 * A cube has no pole at all, and a face only stretches by the cosine towards its rim, so the field
 * never folds or tears in view the way a sphere-to-plane fold would.
 */
vec3 cubeFace(vec3 dir) {
    vec3 a = abs(dir);
    float face;
    vec2 uv;
    if (a.x >= a.y && a.x >= a.z) {
        face = dir.x > 0.0 ? 0.0 : 1.0;
        uv = vec2(dir.z, dir.y) / a.x;
    } else if (a.y >= a.z) {
        face = dir.y > 0.0 ? 2.0 : 3.0;
        uv = vec2(dir.x, dir.z) / a.y;
    } else {
        face = dir.z > 0.0 ? 4.0 : 5.0;
        uv = vec2(dir.x, dir.y) / a.z;
    }
    return vec3(uv * 0.5 + 0.5 + hash11(face * 7.0 + 1.0) * 23.0, face);
}

void main() {
    // addressed by the direction the eye looks at, so the field stays at infinity while the camera moves
    vec3 face = cubeFace(normalize(viewDir));
    fragColor = vec4(gapField(face.xy, seed), 1.0);
}
