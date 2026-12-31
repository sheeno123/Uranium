#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform float Flip;
uniform mat4 FromScreen;
uniform vec3 Camera;
uniform vec3 ToLight;
uniform float Sea;

in vec2 texCoord;
in vec2 spot;

out vec4 fragColor;
vec3 look_place(vec2 where, float depth) {
    vec4 place = FromScreen * vec4(where, Flip > 0.5 ? depth : depth * 2.0 - 1.0, 1.0);
    return place.xyz / place.w;
}

// Which way the surface looks, from the pixels beside this one. Takes the side that is closer, so that edges stay sharp.
vec3 look_normal(ivec2 pixel, vec3 here, sampler2D depths) {
    vec2 size = vec2(textureSize(depths, 0));
    vec2 one = vec2(2.0, Flip > 0.5 ? -2.0 : 2.0) / size;
    ivec2 last = ivec2(size) - 1;
    vec3 east = look_place(spot + vec2(one.x, 0.0), texelFetch(depths, clamp(pixel + ivec2(1, 0), ivec2(0), last), 0).r) - here;
    vec3 west = here - look_place(spot - vec2(one.x, 0.0), texelFetch(depths, clamp(pixel - ivec2(1, 0), ivec2(0), last), 0).r);
    vec3 north = look_place(spot + vec2(0.0, one.y), texelFetch(depths, clamp(pixel + ivec2(0, 1), ivec2(0), last), 0).r) - here;
    vec3 south = here - look_place(spot - vec2(0.0, one.y), texelFetch(depths, clamp(pixel - ivec2(0, 1), ivec2(0), last), 0).r);
    vec3 across = dot(east, east) < dot(west, west) ? east : west;
    vec3 along = dot(north, north) < dot(south, south) ? north : south;
    vec3 normal = cross(across, along);
    normal = normalize(dot(normal, normal) > 0.0 ? normal : vec3(0.0, 1.0, 0.0));
    normal *= dot(normal, here) > 0.0 ? -1.0 : 1.0;
    vec3 axis = abs(normal);
    float most = max(axis.x, max(axis.y, axis.z));
    return most > 0.95 ? sign(normal) * step(vec3(most), axis) : normal;
}

// See dev.uranium.client.look.NearBlocks for how the blocks around the camera lie in these pictures. They wrap around.
int look_bits(sampler2D from, ivec3 cell, int perTexel, int start) {
    ivec3 c = cell & ivec3(255, 127, 255);
    int section = (c.x >> 4) | ((c.z >> 4) << 4) | ((c.y >> 4) << 8);
    int number = ((c.y & 15) << 8) | ((c.z & 15) << 4) | (c.x & 15);
    vec4 bytes = texelFetch(from, ivec2(start + number / perTexel, section), 0);
    int part = number * 4 / perTexel & 3;
    float value = part == 0 ? bytes.r : part == 1 ? bytes.g : part == 2 ? bytes.b : bytes.a;
    return int(value * 255.0 + 0.5) >> (number & (perTexel / 4 - 1)) * (32 / perTexel);
}

bool look_solid(ivec3 cell) {
    return (look_bits(Sampler1, cell, 32, 0) & 1) != 0;
}

bool look_water(ivec3 cell) {
    return (look_bits(Sampler1, cell, 32, 128) & 1) != 0;
}

// Goes from block to block towards the light.
float look_reaches(vec3 from, vec3 direction) {
    ivec3 cell = ivec3(floor(from));
    ivec3 center = ivec3(floor(Camera));
    ivec3 onwards = ivec3(sign(direction));
    vec3 each = 1.0 / max(abs(direction), vec3(0.00001));
    vec3 next = mix(from - vec3(cell), vec3(cell) + 1.0 - from, step(vec3(0.0), direction)) * each;
    for (int i = 0; i < 110; i++) {
        if (next.x < next.y && next.x < next.z) {
            cell.x += onwards.x;
            next.x += each.x;
        } else if (next.y < next.z) {
            cell.y += onwards.y;
            next.y += each.y;
        } else {
            cell.z += onwards.z;
            next.z += each.z;
        }
        ivec3 away = abs(cell - center);
        if (away.x > 112 || away.z > 112 || away.y > 48) {
            return 1.0;
        }
        if (look_solid(cell)) {
            return 0.0;
        }
    }
    return 1.0;
}

// Red: how much of the sun gets here. Green: light from the sky. Blue: whether this is the surface of water. Alpha: whether there is anything at all.
void main() {
    ivec2 pixel = ivec2(texCoord * vec2(textureSize(Sampler0, 0)));
    float depth = texelFetch(Sampler0, pixel, 0).r;
    if (depth >= 1.0) {
        fragColor = vec4(1.0, 1.0, 0.0, 0.0);
        return;
    }
    vec3 here = look_place(spot, depth);
    vec3 normal = look_normal(pixel, here, Sampler0);
    // too far away to know the blocks, but the sea is always at the same height
    float sea = abs(here.y - Sea) < 0.06 + 0.0004 * length(here) ? 1.0 : 0.0;
    vec3 beyond = smoothstep(vec3(92.0, 40.0, 92.0), vec3(110.0, 47.0, 110.0), abs(here));
    float outside = max(beyond.x, max(beyond.y, beyond.z));
    if (outside >= 1.0) {
        fragColor = vec4(1.0, 1.0, sea, 1.0);
        return;
    }
    vec3 place = here + Camera;
    float far = length(here);
    vec3 before = place + normal * (0.03 + far * 0.0015);
    ivec3 below = ivec3(floor(place - vec3(0.0, 0.03 + far * 0.0015, 0.0)));
    bool water = normal.y > 0.7 && look_water(below) && !look_water(below + ivec3(0, 1, 0));
    // The edge of a shadow is softer the further away the block is that throws it.
    float noise = fract(52.9829189 * fract(dot(vec2(pixel), vec2(0.06711056, 0.00583715)))) * 6.2831853;
    float wide = 0.022 * sqrt(fract(noise * 7.31));
    vec3 side = normalize(cross(ToLight, vec3(0.0, 0.0, 1.0)));
    vec3 direction = normalize(ToLight + (side * cos(noise) + vec3(0.0, 0.0, 1.0) * sin(noise)) * wide);
    float reaches = dot(normal, ToLight) < -0.1 ? 0.0 : look_reaches(before, direction);
    float sky = float(look_bits(Sampler2, ivec3(floor(place + normal * 0.3)), 8, 0) & 15) / 15.0;
    fragColor = vec4(mix(reaches, 1.0, outside), mix(sky, 1.0, outside), mix(water ? 1.0 : 0.0, sea, outside), 1.0);
}