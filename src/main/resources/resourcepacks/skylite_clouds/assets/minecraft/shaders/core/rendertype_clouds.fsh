#version 330

#moj_import <minecraft:fog.glsl>

in float vertexDistance;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 color = vertexColor;

    // SkyLite: may xa hoa vao mau suong/chan troi (khong chi mo dan nhu vanilla).
    float haze = smoothstep(0.30, 1.0, vertexDistance / max(FogCloudsEnd, 1.0));
    color.rgb = mix(color.rgb, FogColor.rgb, haze * 0.55 * FogColor.a);

    color.a *= 1.0 - linear_fog_value(vertexDistance, 0.0, FogCloudsEnd);
    fragColor = color;
}
