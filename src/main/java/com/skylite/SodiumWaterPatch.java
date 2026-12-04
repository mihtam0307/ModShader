package com.skylite;

import java.util.Locale;

/**
 * [v0.6] Sóng nước + nước lấp lánh cho Sodium (không phụ thuộc Minecraft nên test được riêng).
 *
 * Sodium đọc shader từ trong jar của nó (/assets/sodium/shaders/...), KHÔNG qua resource pack,
 * nên pack không ghi đè được. Mixin (SodiumShaderParserMixin) đưa mã nguồn shader qua hàm này.
 *
 * VERTEX (block_layer_opaque.vsh) - patchVertex:
 *  - nhận ra đỉnh nước (shader không có cờ "nước"):
 *      cao độ lẻ đúng k/9 khối (nước nguồn 8/9, nước chảy 7/9...1/9) và màu đỉnh có xanh lớn hơn đỏ
 *      (nước có tint biome; dung nham màu trắng nên không bị);
 *  - 3 sóng sin dịch đỉnh theo trục Y + bóng sáng/tối nhẹ theo độ dốc;
 *  - gửi sang fragment: v_SkyWater = (cờ nước, giây, x, z trong chunk) và v_SkyView = vị trí so với camera.
 *
 * FRAGMENT (block_layer_opaque.fsh) - patchFragment (cách làm rẻ của các shader pack, không SSR, không thêm pass):
 *  - normal sóng từ 4 sóng sin (như Mellow "WATER_NORMALS" nhưng tính bằng công thức, không cần texture);
 *  - Fresnel: nhìn xiên thì nước phản chiếu "trời" (lấy từ u_FogColor), nhìn thẳng thì trong;
 *  - bóng sáng theo độ dốc sóng; lấp lánh (glint) mờ dần theo khoảng cách.
 *
 * Số sóng trên mỗi 16 khối là số nguyên và vận tốc là số nguyên chu kỳ / 60 giây
 * => liền mạch giữa các chunk và khi u_CurrentTime quay vòng.
 *
 * QUAN TRỌNG: vertex và fragment phải được patch CÙNG NHAU (fragment dùng biến do vertex gửi sang).
 * Mixin chỉ patch fragment khi bật cả waterWaves và waterShine.
 * Nếu Sodium đổi shader (không tìm thấy mốc) thì KHÔNG sửa gì, game chạy như bình thường.
 */
public final class SodiumWaterPatch {
    private static final String ANCHOR_POS = "vec3 position = _vert_position + translation;";
    private static final String ANCHOR_COLOR = "v_Color = _vert_color * texture(u_LightTex, _vert_tex_light_coord);";
    private static final String VS_DECL = "out vec2 v_TexCoord;";

    private static final String FS_DECL = "in vec2 v_TexCoord;";
    private static final String FS_COLOR = "color *= v_Color; // Apply per-vertex color modulator";

    private SodiumWaterPatch() {
    }

    /** Trả về true nếu đây là vertex shader terrain của Sodium. */
    public static boolean isTerrainVertex(String src) {
        return src != null && src.contains("_vert_init();") && src.contains(ANCHOR_POS)
                && src.contains(ANCHOR_COLOR) && src.contains(VS_DECL);
    }

    /** Trả về true nếu đây là fragment shader terrain của Sodium. */
    public static boolean isTerrainFragment(String src) {
        return src != null && src.contains("u_BlockTex") && src.contains(FS_DECL) && src.contains(FS_COLOR)
                && src.contains("_linearFog(");
    }

    /** Trả về mã nguồn đã chèn sóng, hoặc đúng chuỗi gốc nếu không phải/không khớp mốc. */
    public static String patchVertex(String src, float strength) {
        if (!isTerrainVertex(src) || src.contains("SKYLITE_WAVES")) {
            return src;
        }
        String amp = num(Math.max(0f, Math.min(strength, 3f)));
        String code = ANCHOR_POS + "\n"
                + "float skyliteShade = 1.0; // SKYLITE_WAVES\n"
                + "v_SkyWater = vec4(0.0);\n"
                + "int slTi = u_CurrentTime % 60000;\n"
                + "if (slTi < 0) { slTi += 60000; }\n"
                + "float slT = float(slTi) * 0.001;\n"
                + "v_SkyLocal = vec4(_vert_position, slT);\n"
                + "{\n"
                + "    float slY = fract(_vert_position.y);\n"
                + "    float slN = slY * 9.0;\n"
                + "    bool slNinth = abs(slN - floor(slN + 0.5)) < 0.03 && slY > 0.05 && slY < 0.95;\n"
                + "    bool slTint = max(_vert_color.b, _vert_color.g) - _vert_color.r > 0.06;\n"
                + "    if (slNinth && slTint) {\n"
                + "        vec2 slP = _vert_position.xz;\n"
                + "        const float K = 0.39269908; // 2*pi/16\n"
                + "        const float W = 0.10471976; // 2*pi/60\n"
                + "        float p1 = K * dot(slP, vec2(1.0, 2.0)) + W * 36.0 * slT;\n"
                + "        float p2 = K * dot(slP, vec2(2.0, -1.0)) - W * 27.0 * slT;\n"
                + "        float p3 = K * dot(slP, vec2(3.0, 1.0)) + W * 45.0 * slT;\n"
                + "        float wave = 0.040 * sin(p1) + 0.030 * sin(p2) + 0.018 * sin(p3);\n"
                + "        float c1 = 0.040 * cos(p1) * K;\n"
                + "        float c2 = 0.030 * cos(p2) * K;\n"
                + "        float c3 = 0.018 * cos(p3) * K;\n"
                + "        float gx = c1 * 1.0 + c2 * 2.0 + c3 * 3.0;\n"
                + "        float gz = c1 * 2.0 - c2 * 1.0 + c3 * 1.0;\n"
                + "        float amp = " + amp + ";\n"
                + "        position.y += clamp(wave * amp, -slY * 0.6, 0.97 - slY);\n"
                + "        skyliteShade = 1.0 + clamp((gx * 0.6 + gz * 0.8) * 2.4 * amp, -0.16, 0.16);\n"
                + "        v_SkyWater = vec4(1.0, slT, slP);\n"
                + "    }\n"
                + "}";
        String out = src.replace(VS_DECL, VS_DECL + "\nout vec4 v_SkyWater;\nout vec3 v_SkyView;\nout vec4 v_SkyLocal;");
        out = out.replace(ANCHOR_POS, code);
        out = out.replace(ANCHOR_COLOR, ANCHOR_COLOR + "\n    v_Color.rgb *= skyliteShade;\n    v_SkyView = position;");
        return out;
    }

    /**
     * Chèn hiệu ứng mặt nước vào fragment shader. Chỉ gọi khi vertex cũng được patch (patchVertex).
     * strength: 1.0 = mặc định, 0.5 = nhẹ, 2.0 = mạnh (tối đa 2).
     */
    public static String patchFragment(String src, float strength, boolean shineFx, boolean underwaterFx) {
        if (!isTerrainFragment(src) || src.contains("SKYLITE_SHINE")) {
            return src;
        }
        String sh = num(Math.max(0f, Math.min(strength, 2f)));
        String uw = underwaterFx ? "true" : "false";
        String sf = shineFx ? "true" : "false";
        String code = FS_COLOR + "\n"
                + "// SKYLITE_SHINE\n"
                + "{\n"
                + "    const float SH = " + sh + ";\n"
                + "    const float K = 0.39269908; // 2*pi/16\n"
                + "    const float W = 0.10471976; // 2*pi/60\n"
                + "    const bool SL_UNDER_FX = " + uw + ";\n"
                + "    const bool SL_SHINE_FX = " + sf + ";\n"
                + "    float slMask = smoothstep(0.85, 1.0, v_SkyWater.x);\n"
                + "    // camera dang duoi nuoc: suong ngan + mau suong xanh toi (nuoc). Suy ra tu uniform suong nen khong can them uniform.\n"
                + "    float slLumF = dot(u_FogColor.rgb, vec3(0.30, 0.59, 0.11));\n"
                + "    bool slUnder = SL_UNDER_FX && u_EnvironmentFog.y < 100.0 && u_EnvironmentFog.x < 1.0 && u_FogColor.b > u_FogColor.r + 0.08 && slLumF < 0.5;\n"
                + "    vec3 slNg = vec3(0.0, 1.0, 0.0);\n"
                + "    if (slUnder) {\n"
                + "        slNg = normalize(cross(dFdx(v_SkyView), dFdy(v_SkyView)));\n"
                + "    }\n"
                + "    if (slMask > 0.0) {\n"
                + "        float slT = v_SkyWater.y;\n"
                + "        vec2 slP = v_SkyWater.zw;\n"
                + "        float a1 = K * dot(slP, vec2( 2.0,  1.0)) + W * 54.0 * slT;\n"
                + "        float a2 = K * dot(slP, vec2(-1.0,  3.0)) - W * 42.0 * slT;\n"
                + "        float a3 = K * dot(slP, vec2( 5.0, -4.0)) + W * 66.0 * slT;\n"
                + "        float a4 = K * dot(slP, vec2(-7.0,  6.0)) - W * 78.0 * slT;\n"
                + "        vec2 slG = vec2( 2.0,  1.0) * cos(a1) * 0.35\n"
                + "                 + vec2(-1.0,  3.0) * cos(a2) * 0.30\n"
                + "                 + vec2( 5.0, -4.0) * cos(a3) * 0.16\n"
                + "                 + vec2(-7.0,  6.0) * cos(a4) * 0.10;\n"
                + "        vec3 slN = normalize(vec3(-slG.x * 0.07 * SH, 1.0, -slG.y * 0.07 * SH));\n"
                + "        float slDist = length(v_SkyView);\n"
                + "        vec3 slV = v_SkyView / max(slDist, 0.0001);\n"
                + "        float slCos = clamp(abs(dot(slN, slV)), 0.0, 1.0);\n"
                + "        float slLam = dot(slN, vec3(0.4, 0.8, 0.45));\n"
                + "        if (slUnder) {\n"
                + "            // NHIN LEN MAT NUOC TU DUOI: ngoai goc toi han (~48.6 do) la guong (phan xa toan phan), trong goc la cua so nhin ra troi\n"
                + "            if (slV.y > 0.0) {\n"
                + "                float slTir = 1.0 - smoothstep(0.60, 0.72, slCos);\n"
                + "                float slRip = clamp((slLam / 0.8 - 0.75) / 0.45, 0.0, 1.0);\n"
                + "                vec3 slMirror = u_FogColor.rgb * mix(0.65, 1.05, slRip);\n"
                + "                color.rgb = mix(color.rgb, slMirror, slTir * 0.9 * slMask);\n"
                + "                color.a = mix(color.a, 1.0, slTir * slMask);\n"
                + "                color.rgb += vec3(0.03, 0.08, 0.10) * (1.0 - slTir) * slMask * min(SH, 1.5);\n"
                + "            }\n"
                + "        } else if (SL_SHINE_FX) {\n"
                + "            float slF = 0.04 + 0.96 * pow(1.0 - slCos, 4.0);\n"
                + "            vec3 slR = reflect(slV, slN);\n"
                + "            float slUp = clamp(abs(slR.y), 0.0, 1.0);\n"
                + "            // chi sang khi ngoai troi: dung kenh sang nhat cua mau dinh (da nhan lightmap)\n"
                + "            float slLit = smoothstep(0.2, 0.85, max(v_Color.r, max(v_Color.g, v_Color.b)));\n"
                + "            vec3 slSky = u_FogColor.rgb * mix(vec3(1.0), vec3(0.62, 0.80, 1.12), slUp);\n"
                + "            color.rgb = mix(color.rgb, slSky, clamp(slF * slLit * slMask * 0.85, 0.0, 0.85));\n"
                + "            color.a = mix(color.a, 1.0, clamp(slF * 0.55 * slMask, 0.0, 0.6));\n"
                + "            color.rgb *= mix(1.0, clamp(slLam / 0.8, 0.75, 1.2), 0.55 * slMask);\n"
                + "            float slS = sin(K * dot(slP, vec2( 9.0,  7.0)) + W * 120.0 * slT)\n"
                + "                      * sin(K * dot(slP, vec2(-6.0, 10.0)) - W *  96.0 * slT);\n"
                + "            float slSp = pow(clamp(slS, 0.0, 1.0), 14.0);\n"
                + "            slSp *= slLit * slMask * clamp(0.35 + 2.0 * slF, 0.0, 1.0)\n"
                + "                    * (1.0 - smoothstep(20.0, 90.0, slDist)) * min(SH, 1.5);\n"
                + "            color.rgb += vec3(1.0, 0.96, 0.85) * slSp * 0.55;\n"
                + "            color.a = clamp(color.a + slSp * 0.4, 0.0, 1.0);\n"
                + "        }\n"
                + "    } else if (slUnder) {\n"
                + "        // ANH SANG NHAY DUOI NUOC (caustics) len dia hinh, tinh bang cong thuc, khong texture, khong them pass\n"
                + "        float slDistC = length(v_SkyView);\n"
                + "        float slLitC = smoothstep(0.15, 0.70, max(v_Color.r, max(v_Color.g, v_Color.b)));\n"
                + "        float slFade = 1.0 - smoothstep(14.0, 56.0, slDistC);\n"
                + "        float slUpC = abs(slNg.y);\n"
                + "        float slWgt = mix(0.35, 1.0, slUpC * slUpC);\n"
                + "        vec3 slQ = v_SkyLocal.xyz;\n"
                + "        float slTc = v_SkyLocal.w;\n"
                + "        float q1 = sin(K * dot(slQ.xz, vec2( 3.0,  2.0)) + K * slQ.y * 2.0 + W * 30.0 * slTc);\n"
                + "        float q2 = sin(K * dot(slQ.xz, vec2(-2.0,  3.0)) + K * slQ.y - W * 24.0 * slTc + 1.7 * q1);\n"
                + "        float q3 = sin(K * dot(slQ.xz, vec2( 5.0, -4.0)) - K * slQ.y * 2.0 + W * 36.0 * slTc + 1.3 * q2);\n"
                + "        float slCs = pow(clamp(1.0 - abs(q1 + q2 + q3) * 0.4, 0.0, 1.0), 4.0);\n"
                + "        color.rgb *= 1.0 + slCs * 0.9 * slWgt * slLitC * slFade * min(SH, 1.5);\n"
                + "    }\n"
                + "}";
        String out = src.replace(FS_DECL, FS_DECL + "\nin vec4 v_SkyWater;\nin vec3 v_SkyView;\nin vec4 v_SkyLocal;");
        return out.replace(FS_COLOR, code);
    }

    private static String num(float v) {
        return String.format(Locale.ROOT, "%.4f", v);
    }
}
