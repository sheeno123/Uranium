#version 150

in vec3 Position;

uniform float Flip;

out vec2 texCoord;
out vec2 spot;

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    spot = Position.xy;
    texCoord = vec2(0.5 + 0.5 * Position.x, Flip > 0.5 ? 0.5 - 0.5 * Position.y : 0.5 + 0.5 * Position.y);
}