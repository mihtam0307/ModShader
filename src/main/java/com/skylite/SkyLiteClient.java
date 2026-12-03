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
 * Phần client: lệnh /skylite mở menu bật/tắt + đăng ký resource pack shader (mây khối, sao).
 * Mở menu ở tick kế tiếp (nếu mở ngay trong lệnh thì màn hình chat đóng sẽ đè mất menu).
 */
public class SkyLiteClient implements ClientModInitializer {
    private static boolean openRequested = false;

    @Override
    public void onInitializeClient() {
        // [v0.4] Pack shader nằm trong jar: resourcepacks/skylite_shaders. Mặc định BẬT.
        // Tắt/bật: Options -> Resource Packs ("SkyLite Shaders").
        FabricLoader.getInstance().getModContainer(SkyLite.MOD_ID).ifPresent(container ->
                ResourceLoader.registerBuiltinPack(
                        Identifier.fromNamespaceAndPath(SkyLite.MOD_ID, "skylite_shaders"),
                        container,
                        Component.literal("SkyLite Shaders"),
                        PackActivationType.DEFAULT_ENABLED));

        // [v0.7] Sóng nước + lấp lánh khi KHÔNG dùng Sodium: ghi đè terrain.vsh/.fsh của vanilla.
        // Có Sodium thì game không dùng shader này (Sodium có shader riêng, xem SodiumWaterPatch) nên không xung đột.
        // Tắt/bật: Options -> Resource Packs ("SkyLite Water"). Mặc định BẬT.
        FabricLoader.getInstance().getModContainer(SkyLite.MOD_ID).ifPresent(container ->
                ResourceLoader.registerBuiltinPack(
                        Identifier.fromNamespaceAndPath(SkyLite.MOD_ID, "skylite_water"),
                        container,
                        Component.literal("SkyLite Water"),
                        PackActivationType.DEFAULT_ENABLED));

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
