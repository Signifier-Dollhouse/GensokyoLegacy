#version 150

#moj_import <gensokyolegacy:gap_field.glsl>

in vec4 texProj0;
in vec2 texCoord;
in float seed;

uniform mat4 ProjMat;

out vec4 fragColor;

/**
 * Gap portal block only: the shared field in screen space, clipped to the oval hole the rim artwork leaves open.
 */
void main() {
    vec2 screen = texProj0.xy / texProj0.w;
    // square the units, so a gap sprite keeps its 1:2 aspect at any resolution
    float aspect = ProjMat[1][1] / ProjMat[0][0];
    vec2 p = vec2(screen.x, screen.y / aspect);

    vec2 hole = vec2((texCoord.x - 0.49) / 0.20, (texCoord.y - 0.50) / 0.30);
    float mask = 1.0 - smoothstep(0.70, 1.0, length(hole));
    fragColor = vec4(gapField(p, seed) * mask, 1.0);
}
