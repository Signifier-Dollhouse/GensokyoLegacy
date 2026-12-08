#version 150

in vec3 Position;

void main() {
    // the quad is built in NDC already, so no projection is needed
    gl_Position = vec4(Position.xy, 0.0, 1.0);
}
