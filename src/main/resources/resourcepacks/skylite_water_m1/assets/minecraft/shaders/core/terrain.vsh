#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:chunksection.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
out vec4 skyWater; // SKYLITE_WATER: (co nuoc, giay, x, z)
out vec3 skyView;
out vec4 skyLocal; // (vi tri trong chunk, giay)

vec4 minecraft_sample_lightmap(sampler2D lightMap, ivec2 uv) {
    return texture(lightMap, clamp((uv / 256.0) + 0.5 / 16.0, vec2(0.5 / 16.0), vec2(15.5 / 16.0)));
}

void main() {
    vec3 local = Position;
    float skyliteShade = 1.0;
    skyWater = vec4(0.0);
    // GameTime = tick / 24000 => 1 vong = 1200 giay; so chu ky / 60 giay la so nguyen nen lien mach
    float slT = mod(GameTime * 1200.0, 60.0);
    skyLocal = vec4(Position, slT);
    {
        float slY = fract(Position.y);
        float slN = slY * 9.0;
        bool slNinth = abs(slN - floor(slN + 0.5)) < 0.03 && slY > 0.05 && slY < 0.95;
        bool slTint = max(Color.b, Color.g) - Color.r > 0.06;
        if (slNinth && slTint) {
            vec2 slP = Position.xz;
            const float K = 0.39269908; // 2*pi/16
            const float W = 0.10471976; // 2*pi/60
            float p1 = K * dot(slP, vec2(1.0, 2.0)) + W * 36.0 * slT;
            float p2 = K * dot(slP, vec2(2.0, -1.0)) - W * 27.0 * slT;
            float p3 = K * dot(slP, vec2(3.0, 1.0)) + W * 45.0 * slT;
            float wave = 0.040 * sin(p1) + 0.030 * sin(p2) + 0.018 * sin(p3);
            float c1 = 0.040 * cos(p1) * K;
            float c2 = 0.030 * cos(p2) * K;
            float c3 = 0.018 * cos(p3) * K;
            float gx = c1 * 1.0 + c2 * 2.0 + c3 * 3.0;
            float gz = c1 * 2.0 - c2 * 1.0 + c3 * 1.0;
            float amp = 1.0000;
            local.y += clamp(wave * amp, -slY * 0.6, 0.97 - slY);
            skyliteShade = 1.0 + clamp((gx * 0.6 + gz * 0.8) * 2.4 * amp, -0.16, 0.16);
            skyWater = vec4(1.0, slT, slP);
        }
    }

    vec3 pos = local + (ChunkPosition - CameraBlockPos) + CameraOffset;
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    sphericalVertexDistance = fog_spherical_distance(pos);
    cylindricalVertexDistance = fog_cylindrical_distance(pos);
    vertexColor = Color * minecraft_sample_lightmap(Sampler2, UV2);
    vertexColor.rgb *= skyliteShade;
    skyView = pos;
    texCoord0 = UV0;
}
