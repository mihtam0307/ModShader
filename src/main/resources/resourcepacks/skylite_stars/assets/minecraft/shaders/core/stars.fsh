#version 330

#moj_import <minecraft:dynamictransforms.glsl>

in vec4 starTint;

out vec4 fragColor;

void main() {
    fragColor = ColorModulator * starTint;
}
