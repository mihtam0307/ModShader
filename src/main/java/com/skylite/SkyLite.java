package com.skylite;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.resources.Identifier;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.modifier.ColorModifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * SkyLite - trời / sương / mây / nước / ánh sáng / màu cỏ theo biome (+ sao ban đêm qua timeline trong data/).
 * Phần này chỉ ghi dữ liệu vào biome lúc load, KHÔNG code chạy mỗi frame.
 * Mixin duy nhất (v0.5): chèn sóng nước vào shader terrain của Sodium, chỉ khi có Sodium (xem SodiumWaterPatch).
 * Mây khối / sao dùng 4 shader vanilla được ghi đè (xem resourcepacks/skylite_shaders) => không thêm pass vẽ,
 * gần như không tốn FPS, chạy OpenGL (không cần Vulkan).
 */
public class SkyLite implements ModInitializer {
    public static final String MOD_ID = "skylite";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** [v0.3] Config dùng chung để menu (SkyLiteScreen) đọc/ghi. */
    private static SkyLiteConfig config = new SkyLiteConfig();

    public static SkyLiteConfig config() {
        return config;
    }

    /** Alpha cho màu mây (giống vanilla: 0xCC). */
    private static final int CLOUD_ALPHA = 0xCC000000;

    @Override
    public void onInitialize() {
        final SkyLiteConfig cfg = SkyLiteConfig.load();
        config = cfg;

        // [v0.10] Điều kiện nạp timeline (màu đêm / bình minh-hoàng hôn) theo config + công tắc tổng.
        ResourceConditions.register(FeatureCondition.TYPE);

        BiomeModifications
                .create(Identifier.fromNamespaceAndPath(MOD_ID, "biome_palette"))
                .add(ModificationPhase.POST_PROCESSING, BiomeSelectors.foundInOverworld(), (selection, modification) -> {
                    SkyPalettes.Palette p = SkyPalettes.pick(selection);
                    if (p == null) {
                        return;
                    }
                    var attrs = modification.getAttributes();
                    var fx = modification.getEffects();

                    if (cfg.on(cfg.sky)) {
                        attrs.set(EnvironmentAttributes.SKY_COLOR, p.sky());
                    }
                    if (cfg.on(cfg.fog)) {
                        attrs.set(EnvironmentAttributes.FOG_COLOR, p.fog());
                    }
                    if (cfg.on(cfg.clouds)) {
                        attrs.set(EnvironmentAttributes.CLOUD_COLOR, p.cloud() | CLOUD_ALPHA);
                    }
                    if (cfg.on(cfg.water) && p.water() >= 0) {
                        fx.setWaterColor(p.water());
                        attrs.set(EnvironmentAttributes.WATER_FOG_COLOR, p.waterFog());
                        attrs.set(EnvironmentAttributes.WATER_FOG_END_DISTANCE, p.waterFogEnd());
                    }
                    if (cfg.on(cfg.light) && p.light() >= 0) {
                        // Nhân (không ghi đè) để timeline ngày/đêm vẫn hoạt động.
                        attrs.setModifier(EnvironmentAttributes.SKY_LIGHT_COLOR, ColorModifier.MULTIPLY_RGB, p.light());
                    }
                    if (cfg.on(cfg.fogDistance) && p.fogEnd() > 0f) {
                        attrs.set(EnvironmentAttributes.FOG_END_DISTANCE, p.fogEnd());
                    }
                    if (cfg.on(cfg.biomeTint)) {
                        if (p.grass() >= 0) {
                            fx.setGrassColor(p.grass());
                        }
                        if (p.foliage() >= 0) {
                            fx.setFoliageColor(p.foliage());
                        }
                    }
                });

        if (cfg.enabled && cfg.cloudHeight > 0f) {
            BiomeModifications
                    .create(Identifier.fromNamespaceAndPath(MOD_ID, "cloud_height"))
                    .add(ModificationPhase.POST_PROCESSING, BiomeSelectors.foundInOverworld(), (selection, modification) ->
                            modification.getAttributes().set(EnvironmentAttributes.CLOUD_HEIGHT, cfg.cloudHeight));
        }

        // [v0.4] Sao ban đêm KHÔNG còn làm ở đây.
        // Lý do (lỗi v0.3): modifier của biome chạy TRƯỚC timeline ngày/đêm; timeline vanilla dùng "maximum"
        // nên ghi đè kết quả => nhân độ sáng sao ở biome không có tác dụng. Giờ làm bằng timeline trong
        // data/skylite/timeline/night_sky.json (gắn vào tag data/minecraft/tags/timeline/in_overworld.json).

        LOGGER.info("[SkyLite] OK enabled={} sky={} fog={} clouds={} water={} light={} biomeTint={} fogDistance={} cloudHeight={}",
                cfg.enabled, cfg.sky, cfg.fog, cfg.clouds, cfg.water, cfg.light, cfg.biomeTint, cfg.fogDistance, cfg.cloudHeight);
    }
}
