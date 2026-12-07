#version 150

#moj_import <projection.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int SkyPass;

out vec4 texProj0;
out vec3 viewDir;
out vec2 texCoord;
out float seed;

void main() {
    vec4 clip;
    if (SkyPass == 1) {
        // the sky quad is already in clip space, so it covers the whole screen
        clip = vec4(Position.xy, 1.0, 1.0);
    } else {
        clip = ProjMat * ModelViewMat * vec4(Position, 1.0);
    }
    gl_Position = clip;
    // the pixel's own ray, so the field reads as a space at infinity instead of a picture on the quad
    vec2 ndc = clip.xy / clip.w;
    viewDir = transpose(mat3(ModelViewMat)) * vec3(ndc.x / ProjMat[0][0], ndc.y / ProjMat[1][1], -1.0);
    // vanilla end portal trick: the portal field is addressed by the projected position, not by the quad
    texProj0 = projection_from_position(clip);
    texCoord = UV0;
    seed = Color.r;
}
