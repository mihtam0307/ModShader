package com.skylite;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Phần client: lệnh /skylite mở menu bật/tắt + đăng ký các resource pack shader (trời, mây khối, sao, nước) theo config.
 * Mở menu ở tick kế tiếp (nếu mở ngay trong lệnh thì màn hình chat đóng sẽ đè mất menu).
 */
public class SkyLiteClient implements ClientModInitializer {
    private static boolean openRequested = false;

    private static void registerPack(String name, String displayName, boolean enabled) {
        if (!enabled) {
            return;
        }
        FabricLoader.getInstance().getModContainer(SkyLite.MOD_ID).ifPresent(container ->
                ResourceLoader.registerBuiltinPack(
                        Identifier.fromNamespaceAndPath(SkyLite.MOD_ID, name),
                        container,
                        Component.literal(displayName),
                        PackActivationType.ALWAYS_ENABLED));
    }

    @Override
    public void onInitializeClient() {
        // [v0.10] Mỗi hiệu ứng shader là một pack riêng trong jar (resourcepacks/...). Chỉ ĐĂNG KÝ pack khi hiệu ứng bật
        // và công tắc tổng bật; đã đăng ký thì luôn bật (ALWAYS_ENABLED) nên việc bật/tắt do menu /skylite quyết định.
        // Đăng ký lúc khởi động nên đổi trong menu cần khởi động lại game.
        final SkyLiteConfig cfg = SkyLite.config();
        registerPack("skylite_sky", "SkyLite Sky", cfg.on(cfg.skyGradient));
        registerPack("skylite_clouds", "SkyLite Clouds", cfg.on(cfg.cloudShader));
        registerPack("skylite_stars", "SkyLite Stars", cfg.on(cfg.starShader));

        // Nước khi KHÔNG dùng Sodium (Sodium có shader riêng, xem SodiumWaterPatch): 7 biến thể theo
        // bit 1 = sóng, 2 = lấp lánh, 4 = dưới nước. Không bật hiệu ứng nước nào thì không đăng ký.
        final int waterMask = (cfg.on(cfg.waterWaves) ? 1 : 0) | (cfg.on(cfg.waterShine) ? 2 : 0) | (cfg.on(cfg.waterUnder) ? 4 : 0);
        registerPack("skylite_water_m" + waterMask, "SkyLite Water", waterMask > 0);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("skylite").executes(ctx -> {
                    openRequested = true;
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openRequested) {
                openRequested = false;
                client.setScreen(new SkyLiteScreen(null));
            }
        });
    }
}
