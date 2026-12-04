#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec3 skyDir;

out vec4 fragColor;

// ---- SkyLite: chinh tai day ----
// Do cong cua chan troi. Lon hon = vung mau chan troi hep hon, dinh troi xanh dam hon.
const float HORIZON_POWER = 2.6;
// 0 = nhu vanilla (mot mau phang), 1 = sat chan troi hoan toan la mau suong.
const float HORIZON_MIX = 0.85;
// ---------------------------------

// Nhieu nho +-0.5/255 de gradient khong bi soc bac (banding) tren man hinh 8-bit.
float dither(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

void main() {
    // Dia troi tren (y > 0): chuyen mau tu dinh troi (mau troi) xuong chan troi (mau suong).
    // Dia duoi (y < 0, mat den duoi chan troi) giu nguyen nhu vanilla.
    float up = step(0.0, skyDir.y);
    float s = clamp(normalize(skyDir).y, 0.0, 1.0);
    float h = pow(1.0 - s, HORIZON_POWER) * HORIZON_MIX * up;

    vec3 sky = mix(ColorModulator.rgb, FogColor.rgb, h);
    sky += (dither(gl_FragCoord.xy) - 0.5) * (1.0 / 255.0) * up;

    // Phan suong cua vanilla giu nguyen (duoi nuoc, dung mua, v.v. van hoat dong nhu cu).
    fragColor = apply_fog(vec4(sky, ColorModulator.a), sphericalVertexDistance, cylindricalVertexDistance, 0.0, FogSkyEnd, FogSkyEnd, FogSkyEnd, FogColor);
}
