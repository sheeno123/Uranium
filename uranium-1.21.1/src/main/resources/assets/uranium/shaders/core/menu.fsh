#version 150

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

// Colors are already multiplied by their alpha. Light has an alpha of 0: it only adds, and must not be left out for that.
void main() {
    fragColor = texture(Sampler0, texCoord0) * vertexColor;
}
