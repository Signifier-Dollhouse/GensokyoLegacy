#version 150

#moj_import <gensokyolegacy:gap_field.glsl>

in vec4 texProj0;
in float seed;

out vec4 fragColor;

uniform mat4 ProjMat;

/**
 * Gap portal block only: the shared field in screen space, drawn on the hexagon the old end-portal
 * mesh covered so it stays behind the rim.
 */
void main() {
    vec2 screen = texProj0.xy / texProj0.w;
    // square the units, so a gap sprite keeps its aspect at any resolution
    float aspect = ProjMat[1][1] / ProjMat[0][0];
    vec2 p = vec2(screen.x, screen.y / aspect);

    vec3 field = gapField(p, seed);
    // no blending: an empty pixel has to vanish so the dark back shows through
    if (max(field.r, max(field.g, field.b)) <= 0.0) {
        discard;
    }
    fragColor = vec4(field, 1.0);
}
