package com.skylite;

import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/** Màu RGB (0xRRGGBB) cho từng nhóm biome. Giá trị -1 = không đổi (giữ vanilla). */
public final class SkyPalettes {
    private SkyPalettes() {}

    public record Palette(
            int sky, int fog, int cloud,
            int water, int waterFog, float waterFogEnd,
            int light, float fogEnd,
            int grass, int foliage) {

        static Palette of(int sky, int fog, int cloud) {
            return new Palette(sky, fog, cloud, -1, -1, -1f, -1, -1f, -1, -1);
        }
        Palette water(int water, int waterFog, float end) {
            return new Palette(sky, fog, cloud, water, waterFog, end, light, fogEnd, grass, foliage);
        }
        Palette light(int light) {
            return new Palette(sky, fog, cloud, water, waterFog, waterFogEnd, light, fogEnd, grass, foliage);
        }
        Palette fogEnd(float fogEnd) {
            return new Palette(sky, fog, cloud, water, waterFog, waterFogEnd, light, fogEnd, grass, foliage);
        }
        Palette tint(int grass, int foliage) {
            return new Palette(sky, fog, cloud, water, waterFog, waterFogEnd, light, fogEnd, grass, foliage);
        }
    }

    // sky, fog, cloud  ->  water, waterFog, waterFogEnd  ->  light  ->  fogEnd  ->  grass, foliage
    private static final Palette DESERT   = Palette.of(0x88B4E8, 0xEBD3A6, 0xFFF1DC).water(0x3FA5D8, 0x1E6E96, 70f).light(0xFFF1D6);
    private static final Palette BADLANDS = Palette.of(0x86B0E4, 0xEBC29A, 0xFFE9D6).water(0x4BA0C8, 0x2A6A88, 64f).light(0xFFE9CE);
    private static final Palette OCEAN    = Palette.of(0x5FA5F5, 0xAED6F1, 0xFFFFFF).water(0x2F8FE0, 0x0E4A8C, 96f).light(0xF2F8FF);
    private static final Palette TROPIC   = Palette.of(0x4FA8F7, 0xB5E6F0, 0xFFFFFF).water(0x2EC4E0, 0x0E7088, 110f).light(0xF4FFFF);
    private static final Palette JUNGLE   = Palette.of(0x58A0F0, 0xB4D9AE, 0xF2FFF0).water(0x2FB39A, 0x14604E, 60f).light(0xF0FFEA).fogEnd(220f).tint(0x4FC22A, 0x3CAF1E);
    private static final Palette SWAMP    = Palette.of(0x7E9E9A, 0x8DA58B, 0xC9D3C9).water(0x4F7A62, 0x2A4A3A, 28f).light(0xE6F0E6).fogEnd(110f);
    private static final Palette SNOWY    = Palette.of(0x8CB6FF, 0xDCE9F7, 0xFFFFFF).water(0x3A78D6, 0x1A3F8A, 64f).light(0xEAF2FF);
    private static final Palette TAIGA    = Palette.of(0x7FAAF0, 0xC5D8CF, 0xEEF3F6).water(0x3478C8, 0x174A82, 64f).light(0xF0F6F8);
    private static final Palette MOUNTAIN = Palette.of(0x6FA6FF, 0xCFE0F2, 0xFFFFFF).water(0x3484E0, 0x1A5090, 80f).light(0xF0F6FF);
    private static final Palette SAVANNA  = Palette.of(0x80ADEE, 0xF1DDB4, 0xFFF3E0).water(0x3FA0D0, 0x1E6890, 64f).light(0xFFEFD2).tint(0xA8B83A, 0x8FA82E);
    private static final Palette FOREST   = Palette.of(0x78A8F5, 0xC3D9C6, 0xF5FFF7).water(0x3A86DA, 0x1A4E8C, 64f).light(0xF4FFF0).tint(0x6CC04A, 0x4FA832);
    private static final Palette DARKFOR  = Palette.of(0x6F98D8, 0x93A592, 0xD5DDD6).water(0x3F72B8, 0x1E4272, 48f).light(0xE6EDE6).fogEnd(170f);
    private static final Palette CHERRY   = Palette.of(0x9DBBFF, 0xF4D5E5, 0xFFEAF3).water(0x5AA8F0, 0x2E5FA8, 64f).light(0xFFEFF6);
    private static final Palette MUSHROOM = Palette.of(0xA98BE8, 0xDCC6F2, 0xF3E8FF).water(0x7A6CE0, 0x3A2E88, 64f).light(0xF4EAFF);
    private static final Palette PALE     = Palette.of(0xB9C0C8, 0xCBD0D5, 0xDDE1E5).light(0xE8EAEC).fogEnd(130f);

    public static Palette pick(BiomeSelectionContext c) {
        // Biome hang động: không đụng (không thấy trời)
        if (is(c, Biomes.DEEP_DARK) || is(c, Biomes.LUSH_CAVES) || is(c, Biomes.DRIPSTONE_CAVES)) {
            return null;
        }
        // Biome cụ thể trước
        if (is(c, Biomes.DESERT)) return DESERT;
        if (is(c, Biomes.SWAMP) || is(c, Biomes.MANGROVE_SWAMP)) return SWAMP;
        if (is(c, Biomes.MUSHROOM_FIELDS)) return MUSHROOM;
        if (is(c, Biomes.CHERRY_GROVE)) return CHERRY;
        if (is(c, Biomes.PALE_GARDEN)) return PALE;
        if (is(c, Biomes.DARK_FOREST)) return DARKFOR;
        if (is(c, Biomes.WARM_OCEAN) || is(c, Biomes.LUKEWARM_OCEAN) || is(c, Biomes.DEEP_LUKEWARM_OCEAN)) {
            return TROPIC;
        }
        if (is(c, Biomes.SNOWY_PLAINS) || is(c, Biomes.ICE_SPIKES) || is(c, Biomes.SNOWY_TAIGA)
                || is(c, Biomes.GROVE) || is(c, Biomes.SNOWY_SLOPES) || is(c, Biomes.FROZEN_PEAKS)
                || is(c, Biomes.FROZEN_OCEAN) || is(c, Biomes.DEEP_FROZEN_OCEAN) || is(c, Biomes.FROZEN_RIVER)) {
            return SNOWY;
        }
        // Nhóm theo tag vanilla (biome của mod khác dùng tag này cũng được áp)
        if (c.hasTag(BiomeTags.IS_OCEAN)) return OCEAN;
        if (c.hasTag(BiomeTags.IS_BADLANDS)) return BADLANDS;
        if (c.hasTag(BiomeTags.IS_JUNGLE)) return JUNGLE;
        if (c.hasTag(BiomeTags.IS_SAVANNA)) return SAVANNA;
        if (c.hasTag(BiomeTags.IS_TAIGA)) return TAIGA;
        if (c.hasTag(BiomeTags.IS_MOUNTAIN)) return MOUNTAIN;
        if (c.hasTag(BiomeTags.IS_FOREST)) return FOREST;
        return null;
    }

    private static boolean is(BiomeSelectionContext c, ResourceKey<Biome> key) {
        return c.getBiomeKey().equals(key);
    }
}
