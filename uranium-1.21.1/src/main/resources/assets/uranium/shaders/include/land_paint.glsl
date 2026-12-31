// Four bytes of dev.uranium.client.distant.LandPaints.
ivec4 uranium_look_up(int paint, int part) {
    return ivec4(texelFetch(uranium_Paints, ivec2((paint & 63) * 6 + part, paint >> 6), 0) * 255.0 + 0.5);
}

// One texture of the atlas. Never reads the ones next to it.
vec4 uranium_layer(int paint, int part, vec2 inside, float blocks) {
    ivec4 place = uranium_look_up(paint, part);
    ivec4 large = uranium_look_up(paint, part + 1);
    vec2 size = vec2(large.x | large.y << 8, large.z | large.w << 8);
    float level = log2(max(blocks * size.x, 1.0));
    vec2 texel = level > 0.0 ? inside * size : floor(inside * size) + 0.5;
    vec2 edge = min(vec2(0.5 * exp2(ceil(level))), size * 0.5);
    return textureLod(uranium_Atlas, (vec2(place.x | place.y << 8, place.z | place.w << 8) + clamp(texel, edge, size - edge)) / vec2(textureSize(uranium_Atlas, 0)), level);
}

// The game turns grass, sand and stone differently in every place, so that nobody sees how they repeat.
vec2 uranium_turn(vec2 inside, ivec2 cell) {
    cell &= 2047;
    uint number = uint(cell.x) * 73856093u ^ uint(cell.y) * 19349663u;
    number = (number ^ number >> 13) * 1540483477u;
    inside = (number & 0x8000u) != 0u ? inside.yx : inside;
    return (number & 0x10000u) != 0u ? 1.0 - inside : inside;
}

vec3 uranium_textured(int paint, vec2 face, ivec2 origin, vec3 average, float blocks) {
    ivec4 about = uranium_look_up(paint, 0);
    if ((about.w & 1) == 0) {
        return average;
    }
    vec3 tint = vec3(about.xyz) / 255.0;
    vec2 inside = (about.w & 16) != 0 ? uranium_turn(fract(face), ivec2(floor(face)) + origin) : fract(face);
    vec4 base = uranium_layer(paint, 1, inside, blocks);
    // Through the holes in leaves you see others in the shade.
    vec3 color = mix(average * 0.5, (about.w & 2) != 0 ? base.rgb * tint : base.rgb, base.a);
    if ((about.w & 4) != 0) {
        vec4 over = uranium_layer(paint, 3, inside, blocks);
        color = mix(color, (about.w & 8) != 0 ? over.rgb * tint : over.rgb, over.a);
    }
    return color;
}

// How many blocks are in a pixel. The more, the less of their textures can be seen.
float uranium_blocks(vec2 face) {
    vec2 right = dFdx(face);
    vec2 down = dFdy(face);
    return sqrt(max(dot(right, right), dot(down, down)));
}