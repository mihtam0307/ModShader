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
        final boolean waves = cfg.on(cfg.waterWaves);
        final boolean shine = cfg.on(cfg.waterShine);
        final boolean under = cfg.on(cfg.waterUnder);
        if (!(waves || shine || under)) {
            return source;
        }
        if (SodiumWaterPatch.isTerrainVertex(source)) {
            // Vertex luôn cần nhận ra đỉnh nước (cho lấp lánh/dưới nước); biên độ sóng = 0 khi tắt sóng.
            String patched = SodiumWaterPatch.patchVertex(source, waves ? cfg.waveStrength : 0f);
            SkyLite.LOGGER.info("[SkyLite] Da chen song nuoc vao shader terrain (vertex) cua Sodium");
            return patched;
        }
        if ((shine || under) && SodiumWaterPatch.isTerrainFragment(source)) {
            String patched = SodiumWaterPatch.patchFragment(source, cfg.shineStrength, shine, under);
            SkyLite.LOGGER.info("[SkyLite] Da chen nuoc lap lanh / duoi nuoc vao shader terrain (fragment) cua Sodium");
            return patched;
        }
        return source;
    }
}
