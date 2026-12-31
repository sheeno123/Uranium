#version 150

uniform sampler2D Sampler0;

uniform float Flip;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    fragColor = vec4(texture(Sampler0, Flip > 0.0 ? vec2(texCoord.x, 1.0 - texCoord.y) : texCoord).rgb, 1.0);
}
