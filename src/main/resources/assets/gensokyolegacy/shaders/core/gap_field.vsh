#version 150

#moj_import <projection.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int SkyPass;

out vec4 texProj0;
out vec2 texCoord;
out float seed;

void main() {
    if (SkyPass == 1) {
        // the sky quad is already in clip space, so the whole screen is sampled
        gl_Position = vec4(Position.xy, 1.0, 1.0);
    } else {
        gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    }
    // vanilla end portal trick: the field is addressed by the projected position, not by the quad's corners
    texProj0 = projection_from_position(gl_Position);
    texCoord = UV0;
    seed = Color.r;
}
