#version 150

uniform sampler2D Sampler0;

uniform float Flip;

in vec2 texCoord;

out vec4 fragColor;

const int TAPS = 4;
const float SHAPE = 16.0 / 9.0;

// The middle of the picture in 16:9. Every new pixel is the average of all the old ones that fall into it: each tap lies between
// four of them and gets their average for free.
void main() {
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 part = min(vec2(1.0), vec2(size.y * SHAPE / size.x, size.x / SHAPE / size.y));
    vec2 place = Flip > 0.0 ? vec2(texCoord.x, 1.0 - texCoord.y) : texCoord;
    vec2 start = 0.5 + (place - 0.5) * part;
    vec2 pixel = vec2(dFdx(texCoord.x), dFdy(texCoord.y)) * part;
    vec3 sum = vec3(0.0);
    for (int y = 0; y < TAPS; y++) {
        for (int x = 0; x < TAPS; x++) {
            sum += texture(Sampler0, start + pixel * ((vec2(x, y) + 0.5) / float(TAPS) - 0.5)).rgb;
        }
    }

    fragColor = vec4(sum / float(TAPS * TAPS), 1.0);
}
