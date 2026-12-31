#version 150

// Without a hole the graphics card can leave out what is hidden before it paints it
#define PAINTED
uniform vec3 Center;
uniform vec3 Place;
#moj_import <uranium:distant_land.glsl>
