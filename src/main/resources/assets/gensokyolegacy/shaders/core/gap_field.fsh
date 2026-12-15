#version 150

#moj_import <gensokyolegacy:gap_field.glsl>

in vec3 viewDir;
in float seed;

out vec4 fragColor;

void main() {
    // addressed by the direction the eye looks at, so the field stays at infinity while the camera moves;
    // dimmed from the portal's strength, because the sky fills the whole background
    fragColor = vec4(gapFieldDir(normalize(viewDir), seed) * 0.65, 1.0);
}
