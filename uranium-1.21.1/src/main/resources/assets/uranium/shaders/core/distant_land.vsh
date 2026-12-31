#version 150

in vec3 Position;
in vec4 Color;
in ivec2 UV2;

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Offset;
uniform vec3 Place;

out vec3 fromCamera;
out vec3 section;
out vec2 face;
flat out vec3 landColor;
flat out vec3 landLight;
flat out vec4 side;
flat out int landPaint;

void main() {
    fromCamera = Position + Offset;
    gl_Position = ProjMat * ModelViewMat * vec4(fromCamera, 1.0);
    // Faces belong to the block behind them. The alpha says which side it is, see dev.uranium.client.distant.LandPatch.
    int kind = int(Color.a * 255.0 + 0.5);
    vec3 outwards = kind == 0 ? vec3(0.0, 0.0, -1.0) : kind == 1 ? vec3(-1.0, 0.0, 0.0) : kind == 3 ? vec3(1.0, 0.0, 0.0) : kind == 4 ? vec3(0.0, 0.0, 1.0) : kind == 6 ? vec3(0.0, -1.0, 0.0) : vec3(0.0, 1.0, 0.0);
    float shade = kind == 0 || kind == 4 ? 0.8 : kind == 1 || kind == 3 ? 0.6 : kind == 6 ? 0.5 : 1.0;
    side = vec4(outwards, kind == 5 ? 1.0 : 0.0);
    section = (Position + Place - outwards * 0.02) / 16.0;
    // Textures on walls start at the upper left corner.
    face = kind == 0 || kind == 4 ? vec2(kind == 0 ? -Position.x : Position.x, -Position.y) : kind == 1 || kind == 3 ? vec2(kind == 3 ? -Position.z : Position.z, -Position.y) : Position.xz;
    landColor = Color.rgb;
    landLight = shade * texelFetch(Sampler2, ivec2(UV2.y & 15, UV2.y >> 4), 0).rgb;
    landPaint = UV2.x - 1;
}