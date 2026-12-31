#version 150

// Water: how much like a mirror it is from the side, from the original's look_mirroring.
float look_mirroring(float facing) {
    float side = 1.0 - clamp(facing, 0.0, 1.0);
    return 0.05 + 0.95 * side * side * side;
}

// How much sun falls on a face. One that the light only brushes still gets a little.
float look_facing(vec3 normal, vec3 toLight) {
    float facing = dot(normal, toLight);
    float height = toLight.y * toLight.y;
    float brushed = 0.09 * height * height;
    return facing > 0.0 ? mix(brushed, 1.0, facing) : brushed * exp(5.0 * facing);
}

// Like film: dark things keep their colors, and bright ones never become flat white.
vec3 look_tone(vec3 color) {
    vec3 over = max(color - vec3(0.5), vec3(0.0));
    color = sqrt(min(color, vec3(0.5)) + 0.5 * over / (over + 0.6));
    float gray = dot(color, vec3(0.299, 0.587, 0.114));
    return clamp(mix(vec3(gray), color, 1.1), 0.0, 1.0);
}

// The picture already has the light of the game in it. This takes the place of the part of it that comes from the sky.
vec3 look_lit(vec3 color, vec3 normal, vec3 toLight, vec3 direct, vec3 ambient, float shadow, float sky) {
    float bounce = 0.12 * clamp(0.45 - 0.55 * normal.y, 0.0, 1.0);
    vec3 light = ambient + direct * (look_facing(normal, toLight) * shadow + bounce);
    return look_tone(color * color * mix(vec3(1.0), light, sky * sky));
}

vec3 look_above(vec3 direction, vec3 zenith, vec3 horizon) {
    return mix(zenith, horizon, exp(-4.2 * max(direction.y, 0.0)));
}