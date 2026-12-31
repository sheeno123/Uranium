#version 150

#moj_import <uranium:look.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform float Flip;
uniform mat4 FromScreen;
uniform vec3 Camera;
uniform vec3 ToLight;
uniform vec3 Direct;
uniform vec3 Ambient;
uniform vec3 Zenith;
uniform vec3 Horizon;
uniform vec2 Fade;
uniform float Clouds;
uniform float Seconds;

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

// One shadow from many: only from pixels on the same surface.
float look_soft(ivec2 pixel, vec3 here, vec3 normal) {
    vec2 size = vec2(textureSize(Sampler1, 0));
    float all = 0.0;
    float weights = 0.0;
    for (int i = 0; i < 25; i++) {
        ivec2 away = ivec2(i - i / 5 * 5 - 2, i / 5 - 2);
        ivec2 there = clamp(pixel + away, ivec2(0), ivec2(size) - 1);
        vec2 where = (vec2(there) + 0.5) / size * 2.0 - 1.0;
        where.y *= Flip > 0.5 ? -1.0 : 1.0;
        vec3 other = look_place(where, texelFetch(Sampler1, there, 0).r) - here;
        float weight = step(abs(dot(other, normal)), 0.03 + 0.002 * length(here)) + 0.0001;
        all += texelFetch(Sampler2, there, 0).r * weight;
        weights += weight;
    }
    return all / weights;
}

vec3 look_waves(vec2 place) {
    vec2 slope = vec2(0.0);
    slope += vec2(0.8, 0.6) * cos(dot(place, vec2(0.8, 0.6)) * 1.1 + Seconds * 1.3);
    slope += vec2(-0.5, 0.86) * cos(dot(place, vec2(-0.5, 0.86)) * 1.9 + Seconds * 1.7) * 0.7;
    slope += vec2(0.95, -0.3) * cos(dot(place, vec2(0.95, -0.3)) * 3.7 - Seconds * 2.3) * 0.5;
    slope += vec2(0.2, -0.98) * cos(dot(place, vec2(0.2, -0.98)) * 5.3 + Seconds * 2.9) * 0.35;
    return slope.xyy;
}

void main() {
    ivec2 pixel = ivec2(texCoord * vec2(textureSize(Sampler1, 0)));
    vec4 picture = texelFetch(Sampler0, pixel, 0);
    vec4 found = texelFetch(Sampler2, pixel, 0);
    fragColor = vec4(picture.rgb, 1.0);
    if (found.a > 0.5) {
        vec3 here = look_place(spot, texelFetch(Sampler1, pixel, 0).r);
        float far = length(here);
        float much = 1.0 - smoothstep(Fade.x, Fade.y, far);
        // Clouds have their own light.
        if (much > 0.0 && (here.y < Clouds - 0.5 || here.y > Clouds + 5.0)) {
            vec3 normal = found.b > 0.5 ? vec3(0.0, 1.0, 0.0) : look_normal(pixel, here, Sampler1);
            float shadow = look_soft(pixel, here, normal);
            vec3 color = look_lit(picture.rgb, normal, ToLight, Direct, Ambient, shadow, found.g);
            if (found.b > 0.0) {
                vec3 view = here / far;
                vec3 waves = look_waves(here.xz + Camera.xz) * 0.035 / (1.0 + far * 0.03);
                vec3 surface = normalize(vec3(waves.x, 1.0, waves.y));
                vec3 mirrored = reflect(view, surface);
                mirrored.y = abs(mirrored.y);
                vec3 sky = look_above(mirrored, Zenith, Horizon);
                float sun = pow(max(dot(mirrored, ToLight), 0.0), 350.0) * shadow;
                float mirror = look_mirroring(dot(-view, surface)) * found.g * found.b;
                color = mix(color * 0.92, sky, mirror) + Direct * sun * found.b;
            }
            fragColor.rgb = mix(picture.rgb, clamp(color, 0.0, 1.0), much);
        }
    }
}