#moj_import <uranium:look.glsl>

uniform vec3 ToLight;
uniform vec3 Direct;
uniform vec3 Ambient;
uniform vec3 Zenith;
uniform vec3 Horizon;
uniform vec2 Fade;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec3 fromCamera;
flat in vec3 landColor;
flat in vec3 landLight;
flat in vec4 side;

out vec4 fragColor;

#ifdef HOLE
uniform sampler2D Sampler0;
in vec3 section;

// One bit for each section that the game draws itself, see dev.uranium.client.distant.RealChunks.
bool isReal(ivec3 place) {
    if (max(abs(place.x), abs(place.z)) > int(Center.z)) {
        return false;
    }
    vec4 bytes = texelFetch(Sampler0, ivec2(place.x + int(Center.x) + 128, place.z + int(Center.y) + 128) & 127, 0);
    int bit = clamp(place.y, 0, 31);
    int part = bit / 8;
    float value = part == 0 ? bytes.r : part == 1 ? bytes.g : part == 2 ? bytes.b : bytes.a;
    return ((int(value * 255.0 + 0.5) >> (bit & 7)) & 1) != 0;
}
#endif

#ifdef PAINTED
uniform sampler2D Sampler1;
uniform sampler2D Sampler3;
in vec2 face;
flat in int landPaint;

#define uranium_Atlas Sampler1
#define uranium_Paints Sampler3
#moj_import <uranium:land_paint.glsl>
#endif

void main() {
    vec3 color = landColor;
#ifdef PAINTED
    float blocks = uranium_blocks(face);
#endif
#ifdef HOLE
    if (isReal(ivec3(floor(section)))) {
        discard;
    }
#endif
#ifdef PAINTED
    float plain = smoothstep(0.35, 0.8, blocks);
    if (landPaint >= 0 && plain < 1.0) {
        color = mix(uranium_textured(landPaint, face, ivec2(Place.xz) + ivec2(Center.xy) * 16, landColor, blocks), color, plain);
    }
#endif
    color *= landLight;
    float away = length(fromCamera);
    float look = smoothstep(Fade.x, Fade.y, away);
    if (look > 0.0) {
        vec3 lit = look_lit(color, side.xyz, ToLight, Direct, Ambient, 1.0, 1.0);
        if (side.w > 0.5) {
            float facing = abs(fromCamera.y) / away;
            lit = mix(lit, look_above(vec3(0.0, facing, 0.0), Zenith, Horizon), look_mirroring(facing));
        }
        color = mix(color, lit, look);
    }
    float fog = smoothstep(FogStart, FogEnd, away);
    fragColor = vec4(mix(color, FogColor.rgb, fog * FogColor.a), 1.0);
}