package com.skylite.mixin;

import com.skylite.SkyLite;
import com.skylite.SodiumWaterPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * [v0.6] Chèn sóng nước (vertex) + nước lấp lánh (fragment) vào shader terrain của Sodium (xem SodiumWaterPatch).
 * Chỉ áp dụng khi có Sodium (SkyLiteMixinPlugin). Nhắm tên theo chuỗi nên SkyLite không cần Sodium để build.
 */
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.shader.ShaderParser", remap = false)
public abstract class SodiumShaderParserMixin {
    @ModifyVariable(
            method = "parseShader(Ljava/lang/String;Lnet/caffeinemc/mods/sodium/client/gl/shader/ShaderConstants;)Lnet/caffeinemc/mods/sodium/client/gl/shader/ShaderParser$ParsedShader;",
            at = @At("HEAD"),
            argsOnly = true,
            remap = false)
    private static String skylite$waterWaves(String source) {
        var cfg = SkyLite.config();
        if (!cfg.waterWaves) {
            return source;
        }
        if (SodiumWaterPatch.isTerrainVertex(source)) {
            String patched = SodiumWaterPatch.patchVertex(source, cfg.waveStrength);
            SkyLite.LOGGER.info("[SkyLite] Da chen song nuoc vao shader terrain (vertex) cua Sodium");
            return patched;
        }
        // Fragment dung bien do vertex gui sang => chi patch khi vertex cung duoc patch (waterWaves bat).
        if (cfg.waterShine && SodiumWaterPatch.isTerrainFragment(source)) {
            String patched = SodiumWaterPatch.patchFragment(source, cfg.shineStrength, cfg.waterUnder);
            SkyLite.LOGGER.info("[SkyLite] Da chen nuoc lap lanh vao shader terrain (fragment) cua Sodium");
            return patched;
        }
        return source;
    }
}
