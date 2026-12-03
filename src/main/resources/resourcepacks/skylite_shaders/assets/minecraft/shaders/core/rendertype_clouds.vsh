#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

const int FLAG_MASK_DIR = 7;
const int FLAG_INSIDE_FACE = 1 << 4;
const int FLAG_USE_TOP_COLOR = 1 << 5;
const int FLAG_EXTRA_Z = 1 << 6;
const int FLAG_EXTRA_X = 1 << 7;

// ---- SkyLite: chinh tai day ----
// Do day (chieu cao) cua khoi may so voi vanilla. 1.0 = vanilla.
const float THICKNESS = 1.5;
// Mau anh trang nhe ban dem len may (RGB cong them).
const vec3 MOON_TINT = vec3(0.030, 0.045, 0.095);
// ---------------------------------

layout(std140) uniform CloudInfo {
    vec4 CloudColor;
    vec3 CloudOffset;
    vec3 CellSize;
};

uniform isamplerBuffer CloudFaces;

out float vertexDistance;
out vec4 vertexColor;

const vec3[] vertices = vec3[](
    // Bottom face
    vec3(1, 0, 0),
    vec3(1, 0, 1),
    vec3(0, 0, 1),
    vec3(0, 0, 0),
    // Top face
    vec3(0, 1, 0),
    vec3(0, 1, 1),
    vec3(1, 1, 1),
    vec3(1, 1, 0),
    // North face
    vec3(0, 0, 0),
    vec3(0, 1, 0),
    vec3(1, 1, 0),
    vec3(1, 0, 0),
    // South face
    vec3(1, 0, 1),
    vec3(1, 1, 1),
    vec3(0, 1, 1),
    vec3(0, 0, 1),
    // West face
    vec3(0, 0, 1),
    vec3(0, 1, 1),
    vec3(0, 1, 0),
    vec3(0, 0, 0),
    // East face
    vec3(1, 0, 0),
    vec3(1, 1, 0),
    vec3(1, 1, 1),
    vec3(1, 0, 1)
);

// SkyLite: mat tren am nhe, mat duoi/hong nga xanh (bong do bau troi) thay vi xam.
const vec3[] faceColors = vec3[](
    // Bottom face
    vec3(0.58, 0.63, 0.74),
    // Top face
    vec3(1.00, 0.99, 0.96),
    // North face
    vec3(0.72, 0.76, 0.86),
    // South face
    vec3(0.72, 0.76, 0.86),
    // West face
    vec3(0.84, 0.87, 0.94),
    // East face
    vec3(0.84, 0.87, 0.94)
);

void main() {
    int quadVertex = gl_VertexID % 4;
    int index = (gl_VertexID / 4) * 3;

    int cellX = texelFetch(CloudFaces, index).r;
    int cellZ = texelFetch(CloudFaces, index + 1).r;
    int dirAndFlags = texelFetch(CloudFaces, index + 2).r;
    int direction = dirAndFlags & FLAG_MASK_DIR;
    bool isInsideFace = (dirAndFlags & FLAG_INSIDE_FACE) == FLAG_INSIDE_FACE;
    bool useTopColor = (dirAndFlags & FLAG_USE_TOP_COLOR) == FLAG_USE_TOP_COLOR;
    cellX = (cellX << 1) | ((dirAndFlags & FLAG_EXTRA_X) >> 7);
    cellZ = (cellZ << 1) | ((dirAndFlags & FLAG_EXTRA_Z) >> 6);
    vec3 faceVertex = vertices[(direction * 4) + (isInsideFace ? 3 - quadVertex : quadVertex)];

    vec3 local = faceVertex * CellSize;
    local.y *= THICKNESS;
    vec3 pos = local + (vec3(cellX, 0, cellZ) * CellSize) + CloudOffset;
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    vertexDistance = fog_spherical_distance(pos);

    // Mat hong toi dan xuong day khoi may
    vec3 face = useTopColor ? faceColors[1] : faceColors[direction];
    float side = (direction >= 2 && !useTopColor) ? 1.0 : 0.0;
    float grad = mix(1.0, mix(0.8, 1.0, faceVertex.y), side);

    // Ban dem: CloudColor bi timeline nhan toi (~0.15). Do do sang -> may nhan them anh trang xanh.
    float lum = dot(CloudColor.rgb, vec3(1.0 / 3.0));
    float night = 1.0 - smoothstep(0.12, 0.55, lum);

    vec3 rgb = face * grad * CloudColor.rgb + MOON_TINT * night * grad;
    vertexColor = vec4(rgb, CloudColor.a);
}
