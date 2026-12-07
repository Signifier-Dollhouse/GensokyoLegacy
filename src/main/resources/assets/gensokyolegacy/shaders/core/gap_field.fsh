#version 150

#moj_import <gensokyolegacy:gap_field.glsl>

in vec4 texProj0;
in float seed;

out vec4 fragColor;

void main() {
    fragColor = vec4(gapField(texProj0, seed), 1.0);
}
