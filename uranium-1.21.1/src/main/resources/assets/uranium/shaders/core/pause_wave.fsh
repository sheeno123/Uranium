#version 150

// A green radioactive front sweeps from the horizon to the player along the real depth of the world, and leaves it almost black.
// On the way back it runs from the player outwards. One full-screen pass over a copy of the world without hand and HUD.

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

uniform vec3 CamRight;
uniform float MaxDist;
uniform vec3 CamUp;
uniform float CellSize;
uniform vec3 CamForward;
uniform float WaveTime;
uniform vec2 TanHalfFov;
uniform vec2 ScreenSize2;
uniform vec2 DepthRow;
uniform float Pausing;
uniform float Sweeping;
uniform float HasDepth;
uniform float TopFirst;

in vec2 texCoord;

out vec4 fragColor;

const vec3 GREEN = vec3(.385, 1., .24);
const float DARK = .025;    // what is left of the world behind a menu

float hash(vec2 p) {
    p = fract(p * vec2(.1031, .1130));
    p += dot(p, p.yx + 33.33);
    return fract((p.x + p.y) * p.x);
}

vec2 place(vec2 p) {
    return TopFirst > 0. ? vec2(p.x, 1. - p.y) : p;
}

// The middle of a pixel. Without this many places lie exactly between two of them, and every graphics card chooses another one.
vec2 middle(vec2 cells) {
    return place((floor(cells * CellSize) + .5) / ScreenSize2);
}

// 1 = at the camera, 0 = as far as one can see. In the sky it depends on how high one looks.
float nearness(vec2 cells) {
    vec2 p = cells * CellSize / ScreenSize2 * 2. - 1.;
    if (HasDepth == 0.) {
        return clamp(length(p) / 1.415, 0., 1.);
    }

    vec3 d = CamForward + CamRight * p.x * TanHalfFov.x + CamUp * p.y * TanHalfFov.y;
    float z = textureLod(Sampler1, middle(cells), 0.).r;
    if (z >= 1.) {
        return .8 * clamp(abs(normalize(d).y) * 1.25, 0., 1.);
    }

    z = z * 2. - 1.;
    float v = DepthRow.y / (z + DepthRow.x);
    return 1. - clamp(log(max(v * length(d), 1.3) / 1.3) / log(MaxDist), 0., .97);
}

void main() {
    vec2 id = floor(texCoord * ScreenSize2 / CellSize);
    vec3 raw = textureLod(Sampler0, place(texCoord), 0.).rgb;
    vec3 c = vec3(0.);
    for (int i = 0; i < 4; i++) {
        c += textureLod(Sampler0, middle(id + vec2(i & 1, i >> 1) * .5 + .25), 0.).rgb * .25;
    }

    if (Sweeping == 0.) {
        fragColor = vec4(Pausing > 0. ? c * DARK : raw, 1.);
        return;
    }

    float n = nearness(id + .5);
    if (Pausing > 0.) {
        float s = WaveTime - .26 * (sqrt(.36 + 1.6 * n) - .6) / .8;     // seconds since the front passed
        if (s < 0.) {
            fragColor = vec4(mix(raw, GREEN, .59 * exp(s * 45.)), 1.);  // glow just ahead of it
            return;
        }

        float r = hash(id);
        float l = dot(c, vec3(.3, .59, .11));
        float g = exp(-s * (r > .996 ? 6. : 10.)) * (.3 + l * .95) * (.8 + r * .35);    // afterglow, a few embers linger
        float w = exp(-s * 60.) * .7;                                                   // hot edge
        float m = DARK + .55 * exp(-s * 34.);                                           // the world fades
        fragColor = vec4(c * m + vec3(g * .26 + w * .3, g + w, g * .1 + w * .08), 1.);
    } else {
        float s = WaveTime - .15 * (1. - n);
        fragColor = s < 0. ? vec4(c * DARK, 1.) : vec4(mix(raw, GREEN, .66 * exp(-s * 32.)), 1.);
    }
}
