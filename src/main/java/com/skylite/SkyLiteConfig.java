package com.skylite;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Bật/tắt từng phần. File: config/skylite.json (tự tạo lần chạy đầu). */
public final class SkyLiteConfig {
    /** [v0.10] Công tắc tổng: TẮT = tắt toàn bộ hiệu ứng của mod (màu, giờ, shader, nước). Menu: nút "Mod SkyLite". */
    public boolean enabled = true;
    public boolean sky = true;
    public boolean fog = true;
    public boolean clouds = true;
    /** Màu nước + màu sương dưới nước + tầm nhìn dưới nước. */
    public boolean water = true;
    /** Pha màu ánh sáng trời theo biome (nhẹ, nhân với màu gốc nên ban đêm vẫn tối). */
    public boolean light = true;
    /** Màu cỏ / lá theo biome (chỉ một vài biome). */
    public boolean biomeTint = true;
    /** Khoảng cách sương môi trường theo biome. Mặc định TẮT vì chưa test. */
    public boolean fogDistance = false;
    /** Độ cao mây. 0 = giữ nguyên vanilla (192.33). Thử 170-185 cho mây "to" hơn. */
    public float cloudHeight = 0f;
    /** [v0.5] Sóng nước (chỉ khi có Sodium). Áp dụng khi game nạp lại shader (khởi động lại game cho chắc). */
    public boolean waterWaves = true;
    /** [v0.5] Độ cao sóng: 1.0 = mặc định, 0.5 = nhẹ, 2.0 = mạnh (tối đa 3). */
    public float waveStrength = 1.0f;
    /** [v0.6] Nước lấp lánh: phản chiếu trời theo góc nhìn (Fresnel), normal sóng, glint. Cần waterWaves bật. */
    public boolean waterShine = true;
    /** [v0.6] Độ mạnh hiệu ứng nước lấp lánh: 1.0 = mặc định, 0.5 = nhẹ, 2.0 = mạnh (tối đa 2). */
    public float shineStrength = 1.0f;
    /** [v0.8] Hiệu ứng dưới nước (Sodium): nhìn lên mặt nước từ dưới thấy gương/cửa sổ trời + ánh sáng nhảy (caustics). Cần waterShine bật. */
    public boolean waterUnder = true;
    /** [v0.10] Shader chuyển màu đỉnh trời -> chân trời (pack skylite_sky). Cần khởi động lại game. */
    public boolean skyGradient = true;
    /** [v0.10] Shader mây khối (pack skylite_clouds). Cần khởi động lại game. */
    public boolean cloudShader = true;
    /** [v0.10] Shader sao ban đêm (pack skylite_stars). Cần khởi động lại game. */
    public boolean starShader = true;
    /** [v0.10] Màu đêm (timeline night_sky). Cần vào lại thế giới. */
    public boolean nightSky = true;
    /** [v0.10] Bình minh / hoàng hôn (timeline sky_glow). Cần vào lại thế giới. */
    public boolean dayGlow = true;

    /** [v0.10] Công tắc thực tế của một tính năng: tắt mod thì mọi tính năng đều tắt. */
    public boolean on(boolean feature) {
        return enabled && feature;
    }

    /** [v0.10] Dùng cho điều kiện file dữ liệu (FeatureCondition): tên tính năng trong JSON. */
    public boolean isFeatureEnabled(String name) {
        return switch (name) {
            case "night_sky" -> on(nightSky);
            case "day_glow" -> on(dayGlow);
            default -> false;
        };
    }

    // ---------- [v0.7] Mức đồ hoạ định sẵn ----------
    public static final int PRESET_LOW = 0;
    public static final int PRESET_MEDIUM = 1;
    public static final int PRESET_HIGH = 2;
    public static final int PRESET_ULTRA = 3;
    /** Không khớp mức nào = người dùng tự chỉnh. */
    public static final int PRESET_CUSTOM = -1;

    /**
     * Áp dụng mức định sẵn (không đổi công tắc tổng "enabled" và độ cao mây).
     * Yếu: chỉ màu trời/sương/mây/nước + màu theo giờ (dữ liệu, không tốn FPS), không shader.
     * Vừa: + ánh sáng, màu cỏ/lá, 3 shader trời/mây/sao, sóng nước nhẹ.
     * Cao: + nước lấp lánh + hiệu ứng dưới nước (mặc định). Rất Cao: sóng và lấp lánh mạnh hơn.
     */
    public void applyPreset(int preset) {
        sky = true;
        fog = true;
        clouds = true;
        water = true;
        fogDistance = false;
        nightSky = true;
        dayGlow = true;
        switch (preset) {
            case PRESET_LOW -> {
                light = false;
                biomeTint = false;
                skyGradient = false;
                cloudShader = false;
                starShader = false;
                waterWaves = false;
                waterShine = false;
                waterUnder = false;
                waveStrength = 1.0f;
                shineStrength = 1.0f;
            }
            case PRESET_MEDIUM -> {
                light = true;
                biomeTint = true;
                skyGradient = true;
                cloudShader = true;
                starShader = true;
                waterWaves = true;
                waterShine = false;
                waterUnder = false;
                waveStrength = 0.7f;
                shineStrength = 1.0f;
            }
            case PRESET_HIGH -> {
                light = true;
                biomeTint = true;
                skyGradient = true;
                cloudShader = true;
                starShader = true;
                waterWaves = true;
                waterShine = true;
                waterUnder = true;
                waveStrength = 1.0f;
                shineStrength = 1.0f;
            }
            case PRESET_ULTRA -> {
                light = true;
                biomeTint = true;
                skyGradient = true;
                cloudShader = true;
                starShader = true;
                waterWaves = true;
                waterShine = true;
                waterUnder = true;
                waveStrength = 1.5f;
                shineStrength = 1.5f;
            }
            default -> {
            }
        }
    }

    /** Trả về mức đang khớp với cài đặt hiện tại, hoặc PRESET_CUSTOM nếu đã tự chỉnh. */
    public int detectPreset() {
        SkyLiteConfig probe = new SkyLiteConfig();
        for (int preset = PRESET_LOW; preset <= PRESET_ULTRA; preset++) {
            probe.applyPreset(preset);
            if (sky == probe.sky && fog == probe.fog && clouds == probe.clouds && water == probe.water
                    && light == probe.light && biomeTint == probe.biomeTint && fogDistance == probe.fogDistance
                    && waterWaves == probe.waterWaves && waterShine == probe.waterShine && waterUnder == probe.waterUnder
                    && skyGradient == probe.skyGradient && cloudShader == probe.cloudShader && starShader == probe.starShader
                    && nightSky == probe.nightSky && dayGlow == probe.dayGlow
                    && Math.abs(waveStrength - probe.waveStrength) < 0.01f
                    && Math.abs(shineStrength - probe.shineStrength) < 0.01f) {
                return preset;
            }
        }
        return PRESET_CUSTOM;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static SkyLiteConfig load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("skylite.json");
        try {
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    SkyLiteConfig loaded = GSON.fromJson(reader, SkyLiteConfig.class);
                    if (loaded != null) {
                        // ghi lại để file config có đủ các mục mới sau khi nâng cấp
                        Files.writeString(file, GSON.toJson(loaded));
                        return loaded;
                    }
                }
            }
            SkyLiteConfig fresh = new SkyLiteConfig();
            Files.writeString(file, GSON.toJson(fresh));
            return fresh;
        } catch (IOException | RuntimeException e) {
            SkyLite.LOGGER.warn("[SkyLite] Không đọc được config, dùng mặc định", e);
            return new SkyLiteConfig();
        }
    }

    /** [v0.3] Ghi config ra file (menu gọi mỗi khi bấm nút). */
    public void save() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("skylite.json");
        try {
            Files.writeString(file, GSON.toJson(this));
        } catch (IOException e) {
            SkyLite.LOGGER.warn("[SkyLite] Không ghi được config", e);
        }
    }
}
