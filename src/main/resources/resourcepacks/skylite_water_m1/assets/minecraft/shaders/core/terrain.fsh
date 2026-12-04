#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:chunksection.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in vec4 skyWater;
in vec3 skyView;
in vec4 skyLocal;

out vec4 fragColor;

vec4 sampleNearest(sampler2D sampler, vec2 uv, vec2 pixelSize, vec2 du, vec2 dv, vec2 texelScreenSize) {
    // Convert our UV back up to texel coordinates and find out how far over we are from the center of each pixel
    vec2 uvTexelCoords = uv / pixelSize;
    vec2 texelCenter = round(uvTexelCoords) - 0.5f;
    vec2 texelOffset = uvTexelCoords - texelCenter;

    // Move our offset closer to the texel center based on texel size on screen
    texelOffset = (texelOffset - 0.5f) * pixelSize / texelScreenSize + 0.5f;
    texelOffset = clamp(texelOffset, 0.0f, 1.0f);

    uv = (texelCenter + texelOffset) * pixelSize;
    return textureGrad(sampler, uv, du, dv);
}

vec4 sampleNearest(sampler2D source, vec2 uv, vec2 pixelSize) {
    vec2 du = dFdx(uv);
    vec2 dv = dFdy(uv);
    vec2 texelScreenSize = sqrt(du * du + dv * dv);
    return sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);
}

// Rotated Grid Super-Sampling
vec4 sampleRGSS(sampler2D source, vec2 uv, vec2 pixelSize) {
    vec2 du = dFdx(uv);
    vec2 dv = dFdy(uv);

    vec2 texelScreenSize = sqrt(du * du + dv * dv);
    float maxTexelSize = max(texelScreenSize.x, texelScreenSize.y);

    float minPixelSize = min(pixelSize.x, pixelSize.y);

    float transitionStart = minPixelSize * 1.0;
    float transitionEnd = minPixelSize * 2.0;
    float blendFactor = smoothstep(transitionStart, transitionEnd, maxTexelSize);

    float duLength = length(du);
    float dvLength = length(dv);
    float minDerivative = min(duLength, dvLength);
    float maxDerivative = max(duLength, dvLength);

    float effectiveDerivative = sqrt(minDerivative * maxDerivative);

    float mipLevelExact = max(0.0, log2(effectiveDerivative / minPixelSize));

    float mipLevelLow = floor(mipLevelExact);
    float mipLevelHigh = mipLevelLow + 1.0;
    float mipBlend = fract(mipLevelExact);

    const vec2 offsets[4] = vec2[](
    vec2(0.125, 0.375),
    vec2(-0.125, -0.375),
    vec2(0.375, -0.125),
    vec2(-0.375, 0.125)
    );

    vec4 rgssColorLow = vec4(0.0);
    vec4 rgssColorHigh = vec4(0.0);
    for (int i = 0; i < 4; ++i) {
        vec2 sampleUV = uv + offsets[i] * pixelSize;
        rgssColorLow += textureLod(source, sampleUV, mipLevelLow);
        rgssColorHigh += textureLod(source, sampleUV, mipLevelHigh);
    }
    rgssColorLow *= 0.25;
    rgssColorHigh *= 0.25;

    vec4 rgssColor = mix(rgssColorLow, rgssColorHigh, mipBlend);

    vec4 nearestColor = sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);

    return mix(nearestColor, rgssColor, blendFactor);
}

void main() {
    vec4 color = (UseRgss == 1 ? sampleRGSS(Sampler0, texCoord0, 1.0f / TextureSize) : sampleNearest(Sampler0, texCoord0, 1.0f / TextureSize)) * vertexColor;
    // SKYLITE_SHINE
    {
        const float SH = 1.0000;
        const float K = 0.39269908; // 2*pi/16
        const float W = 0.10471976; // 2*pi/60
        const bool SL_UNDER_FX = false;
        const bool SL_SHINE_FX = false;
        float slMask = smoothstep(0.85, 1.0, skyWater.x);
        // camera dang duoi nuoc: suong ngan + mau suong xanh toi (nuoc). Suy ra tu uniform suong nen khong can them uniform.
        float slLumF = dot(FogColor.rgb, vec3(0.30, 0.59, 0.11));
        bool slUnder = SL_UNDER_FX && FogEnvironmentalEnd < 100.0 && FogEnvironmentalStart < 1.0 && FogColor.b > FogColor.r + 0.08 && slLumF < 0.5;
        vec3 slNg = vec3(0.0, 1.0, 0.0);
        if (slUnder) {
            slNg = normalize(cross(dFdx(skyView), dFdy(skyView)));
        }
        if (slMask > 0.0) {
            float slT = skyWater.y;
            vec2 slP = skyWater.zw;
            float a1 = K * dot(slP, vec2( 2.0,  1.0)) + W * 54.0 * slT;
            float a2 = K * dot(slP, vec2(-1.0,  3.0)) - W * 42.0 * slT;
            float a3 = K * dot(slP, vec2( 5.0, -4.0)) + W * 66.0 * slT;
            float a4 = K * dot(slP, vec2(-7.0,  6.0)) - W * 78.0 * slT;
            vec2 slG = vec2( 2.0,  1.0) * cos(a1) * 0.35
                     + vec2(-1.0,  3.0) * cos(a2) * 0.30
                     + vec2( 5.0, -4.0) * cos(a3) * 0.16
                     + vec2(-7.0,  6.0) * cos(a4) * 0.10;
            vec3 slN = normalize(vec3(-slG.x * 0.07 * SH, 1.0, -slG.y * 0.07 * SH));
            float slDist = length(skyView);
            vec3 slV = skyView / max(slDist, 0.0001);
            float slCos = clamp(abs(dot(slN, slV)), 0.0, 1.0);
            float slLam = dot(slN, vec3(0.4, 0.8, 0.45));
            if (slUnder) {
                // NHIN LEN MAT NUOC TU DUOI: ngoai goc toi han (~48.6 do) la guong (phan xa toan phan), trong goc la cua so nhin ra troi
                if (slV.y > 0.0) {
                    float slTir = 1.0 - smoothstep(0.60, 0.72, slCos);
                    float slRip = clamp((slLam / 0.8 - 0.75) / 0.45, 0.0, 1.0);
                    vec3 slMirror = FogColor.rgb * mix(0.65, 1.05, slRip);
                    color.rgb = mix(color.rgb, slMirror, slTir * 0.9 * slMask);
                    color.a = mix(color.a, 1.0, slTir * slMask);
                    color.rgb += vec3(0.03, 0.08, 0.10) * (1.0 - slTir) * slMask * min(SH, 1.5);
                }
            } else if (SL_SHINE_FX) {
                float slF = 0.04 + 0.96 * pow(1.0 - slCos, 4.0);
                vec3 slR = reflect(slV, slN);
                float slUp = clamp(abs(slR.y), 0.0, 1.0);
                // chi sang khi ngoai troi: dung kenh sang nhat cua mau dinh (da nhan lightmap)
                float slLit = smoothstep(0.2, 0.85, max(vertexColor.r, max(vertexColor.g, vertexColor.b)));
                vec3 slSky = FogColor.rgb * mix(vec3(1.0), vec3(0.62, 0.80, 1.12), slUp);
                color.rgb = mix(color.rgb, slSky, clamp(slF * slLit * slMask * 0.85, 0.0, 0.85));
                color.a = mix(color.a, 1.0, clamp(slF * 0.55 * slMask, 0.0, 0.6));
                color.rgb *= mix(1.0, clamp(slLam / 0.8, 0.75, 1.2), 0.55 * slMask);
                float slS = sin(K * dot(slP, vec2( 9.0,  7.0)) + W * 120.0 * slT)
                          * sin(K * dot(slP, vec2(-6.0, 10.0)) - W *  96.0 * slT);
                float slSp = pow(clamp(slS, 0.0, 1.0), 14.0);
                slSp *= slLit * slMask * clamp(0.35 + 2.0 * slF, 0.0, 1.0)
                        * (1.0 - smoothstep(20.0, 90.0, slDist)) * min(SH, 1.5);
                color.rgb += vec3(1.0, 0.96, 0.85) * slSp * 0.55;
                color.a = clamp(color.a + slSp * 0.4, 0.0, 1.0);
            }
        } else if (slUnder) {
            // ANH SANG NHAY DUOI NUOC (caustics) len dia hinh, tinh bang cong thuc, khong texture, khong them pass
            float slDistC = length(skyView);
            float slLitC = smoothstep(0.15, 0.70, max(vertexColor.r, max(vertexColor.g, vertexColor.b)));
            float slFade = 1.0 - smoothstep(14.0, 56.0, slDistC);
            float slUpC = abs(slNg.y);
            float slWgt = mix(0.35, 1.0, slUpC * slUpC);
            vec3 slQ = skyLocal.xyz;
            float slTc = skyLocal.w;
            float q1 = sin(K * dot(slQ.xz, vec2( 3.0,  2.0)) + K * slQ.y * 2.0 + W * 30.0 * slTc);
            float q2 = sin(K * dot(slQ.xz, vec2(-2.0,  3.0)) + K * slQ.y - W * 24.0 * slTc + 1.7 * q1);
            float q3 = sin(K * dot(slQ.xz, vec2( 5.0, -4.0)) - K * slQ.y * 2.0 + W * 36.0 * slTc + 1.3 * q2);
            float slCs = pow(clamp(1.0 - abs(q1 + q2 + q3) * 0.4, 0.0, 1.0), 4.0);
            color.rgb *= 1.0 + slCs * 0.9 * slWgt * slLitC * slFade * min(SH, 1.5);
        }
    }
    color = mix(FogColor * vec4(1, 1, 1, color.a), color, ChunkVisibility);
#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
