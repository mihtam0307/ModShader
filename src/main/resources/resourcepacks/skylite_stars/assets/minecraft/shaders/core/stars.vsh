#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;

out vec4 starTint;

// Hash nguyen: cung ngoi sao (4 dinh) luon ra cung gia tri, khong can uniform/time.
float hash(uint n) {
    n = (n ^ 61u) ^ (n >> 16);
    n *= 9u;
    n ^= n >> 4;
    n *= 0x27d4eb2du;
    n ^= n >> 15;
    return float(n & 0xFFFFu) * (1.0 / 65535.0);
}

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    // Moi ngoi sao = 1 quad = 4 dinh lien tiep
    uint id = uint(gl_VertexID) >> 2;
    float h1 = hash(id);
    float h2 = hash(id + 7919u);
    float h3 = hash(id + 104729u);

    // Phan lon sao mo, it sao sang, rat it sao that sang
    float b = mix(0.50, 1.00, h1 * h1);
    if (h3 > 0.94) {
        b = 1.50;
    }

    // Mau: da so trang xanh, mot so trang vang/cam
    vec3 cool = vec3(0.72, 0.82, 1.00);
    vec3 warm = vec3(1.00, 0.90, 0.72);
    vec3 tint = mix(cool, warm, smoothstep(0.35, 0.90, h2));

    starTint = vec4(tint * b, b);
}
