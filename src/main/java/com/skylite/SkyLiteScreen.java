package com.skylite;

import net.minecraft.ChatFormatting;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * [v0.3] Menu bật/tắt tính năng. Mở bằng lệnh /skylite.
 * [v0.7] Giao diện kính (Glass) + hàng mức đồ hoạ Yếu / Vừa / Cao / Rất Cao.
 * [v0.10] Nút công tắc tổng "Mod SkyLite" (tắt = tắt hết hiệu ứng) + 3 trang công tắc riêng từng hiệu ứng.
 * Chữ lấy từ file lang (assets/skylite/lang) nên không phụ thuộc encoding của source.
 */
public class SkyLiteScreen extends Screen {
    private static final float[] CLOUD_HEIGHTS = {0f, 170f, 180f, 185f};
    private static final String[] PRESET_KEYS = {
            "skylite.preset.low", "skylite.preset.medium", "skylite.preset.high", "skylite.preset.ultra"
    };
    private static final String[] TAB_KEYS = {"skylite.tab.sky", "skylite.tab.cloud", "skylite.tab.water"};
    private static final int COL_W = 150;
    private static final int GAP = 8;

    /** Trang đang xem (giữ lại khi bấm nút làm dựng lại menu). */
    private static int page = 0;

    private final Screen parent;
    private final SkyLiteConfig cfg = SkyLite.config();

    // khung kính, tính lại mỗi lần init()
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public SkyLiteScreen(Screen parent) {
        super(Component.translatable("skylite.menu.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        final int leftX = this.width / 2 - COL_W - GAP / 2;
        final int rightX = this.width / 2 + GAP / 2;
        final int rowH = Math.max(16, Math.min(22, (this.height - 22 - 50) / 6));
        final int btnH = Math.min(20, rowH - 2);
        final int presetY = 22;
        final int tabY = presetY + rowH;
        final int top = tabY + rowH + 2;

        panelX = leftX - 10;
        panelY = 4;
        panelW = COL_W * 2 + GAP + 20;
        panelH = this.height - 8;

        this.addRenderableWidget(new StringWidget(0, 8, this.width, 12, this.title, this.font));

        // Hàng mức đồ hoạ định sẵn (khoá khi tắt mod)
        final int current = cfg.detectPreset();
        final int presetW = (COL_W * 2 + GAP - 3 * 4) / 4;
        for (int i = 0; i < PRESET_KEYS.length; i++) {
            final int preset = i;
            GlassButton b = new GlassButton(leftX + i * (presetW + 4), presetY, presetW, btnH,
                    Component.translatable(PRESET_KEYS[i]), btn -> {
                cfg.applyPreset(preset);
                cfg.save();
                this.rebuildWidgets();
            }).setSelected(current == i);
            b.active = cfg.enabled;
            this.addRenderableWidget(b);
        }

        // Hàng trang: Trời / Mây & giờ / Nước & ánh sáng
        final int tabW = (COL_W * 2 + GAP - 2 * 4) / 3;
        for (int i = 0; i < TAB_KEYS.length; i++) {
            final int tab = i;
            this.addRenderableWidget(new GlassButton(leftX + i * (tabW + 4), tabY, tabW, btnH,
                    Component.translatable(TAB_KEYS[i]), btn -> {
                page = tab;
                this.rebuildWidgets();
            }).setSelected(page == i));
        }

        // Công tắc riêng từng hiệu ứng (khoá khi tắt mod)
        if (page == 0) {
            toggle(leftX, top, COL_W, btnH, "skylite.menu.sky", () -> cfg.sky, v -> cfg.sky = v);
            toggle(leftX, top + rowH, COL_W, btnH, "skylite.menu.fog", () -> cfg.fog, v -> cfg.fog = v);
            toggle(leftX, top + rowH * 2, COL_W, btnH, "skylite.menu.fogdist", () -> cfg.fogDistance, v -> cfg.fogDistance = v);
            toggle(rightX, top, COL_W, btnH, "skylite.menu.skygrad", () -> cfg.skyGradient, v -> cfg.skyGradient = v);
            toggle(rightX, top + rowH, COL_W, btnH, "skylite.menu.stars", () -> cfg.starShader, v -> cfg.starShader = v);
            toggle(rightX, top + rowH * 2, COL_W, btnH, "skylite.menu.night", () -> cfg.nightSky, v -> cfg.nightSky = v);
        } else if (page == 1) {
            toggle(leftX, top, COL_W, btnH, "skylite.menu.clouds", () -> cfg.clouds, v -> cfg.clouds = v);
            toggle(leftX, top + rowH, COL_W, btnH, "skylite.menu.cloudfx", () -> cfg.cloudShader, v -> cfg.cloudShader = v);
            toggle(leftX, top + rowH * 2, COL_W, btnH, "skylite.menu.dayglow", () -> cfg.dayGlow, v -> cfg.dayGlow = v);
            cloudHeightButton(rightX, top, COL_W, btnH);
            cloudStatusButton(rightX, top + rowH, COL_W, btnH);
        } else {
            toggle(leftX, top, COL_W, btnH, "skylite.menu.water", () -> cfg.water, v -> cfg.water = v);
            toggle(leftX, top + rowH, COL_W, btnH, "skylite.menu.waves", () -> cfg.waterWaves, v -> cfg.waterWaves = v);
            toggle(leftX, top + rowH * 2, COL_W, btnH, "skylite.menu.shine", () -> cfg.waterShine, v -> cfg.waterShine = v);
            toggle(rightX, top, COL_W, btnH, "skylite.menu.under", () -> cfg.waterUnder, v -> cfg.waterUnder = v);
            toggle(rightX, top + rowH, COL_W, btnH, "skylite.menu.light", () -> cfg.light, v -> cfg.light = v);
            toggle(rightX, top + rowH * 2, COL_W, btnH, "skylite.menu.tint", () -> cfg.biomeTint, v -> cfg.biomeTint = v);
        }

        // Ghi chú + công tắc tổng (cột trái) + nút Xong (cột phải)
        final int doneY = this.height - 26;
        this.addRenderableWidget(new StringWidget(0, doneY - 14, this.width, 10,
                cfg.enabled
                        ? Component.translatable("skylite.menu.reload").withStyle(ChatFormatting.GRAY)
                        : Component.translatable("skylite.menu.offnote").withStyle(ChatFormatting.RED), this.font));
        this.addRenderableWidget(new GlassButton(leftX, doneY, COL_W, 20,
                label("skylite.menu.master", onOff(cfg.enabled)), b -> {
            cfg.enabled = !cfg.enabled;
            cfg.save();
            this.rebuildWidgets();
        }).setSelected(cfg.enabled));
        this.addRenderableWidget(new GlassButton(rightX, doneY, COL_W, 20,
                Component.translatable("skylite.menu.done"), b -> this.onClose()));
    }

    /** Nền: làm mờ có sẵn của game + khung kính (Glass) ở giữa. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        final int x2 = panelX + panelW;
        final int y2 = panelY + panelH;
        g.fill(panelX, panelY, x2, y2, 0x30101826);
        g.fillGradient(panelX, panelY, x2, panelY + panelH / 3, 0x30FFFFFF, 0x00FFFFFF);
        g.renderOutline(panelX, panelY, panelW, panelH, 0x77FFFFFF);
        g.fill(panelX + 1, panelY + 1, x2 - 1, panelY + 2, 0x66FFFFFF);
    }

    @Override
    public void onClose() {
        cfg.save();
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }

    // ---------- các loại nút ----------

    /** Bấm xong tính lại mức đồ hoạ: rebuildWidgets() để nút mức tự sáng đúng hoặc tắt (Tuỳ chỉnh). */
    private void toggle(int x, int y, int w, int h, String key, Supplier<Boolean> get, Consumer<Boolean> set) {
        GlassButton button = new GlassButton(x, y, w, h, label(key, onOff(get.get())), b -> {
            set.accept(!get.get());
            cfg.save();
            this.rebuildWidgets();
        });
        button.active = cfg.enabled;
        this.addRenderableWidget(button);
    }

    private void cloudHeightButton(int x, int y, int w, int h) {
        GlassButton button = new GlassButton(x, y, w, h, label("skylite.menu.cloudheight", heightText()), b -> {
            int i = nearest(CLOUD_HEIGHTS, cfg.cloudHeight);
            cfg.cloudHeight = CLOUD_HEIGHTS[(i + 1) % CLOUD_HEIGHTS.length];
            cfg.save();
            b.setMessage(label("skylite.menu.cloudheight", heightText()));
        });
        button.active = cfg.enabled;
        this.addRenderableWidget(button);
    }

    /** Mây 3D = chế độ Fancy có sẵn của game. Đổi ngay, không cần vào lại thế giới. */
    private void cloudStatusButton(int x, int y, int w, int h) {
        this.addRenderableWidget(new GlassButton(x, y, w, h, label("skylite.menu.cloud3d", cloudStatusText()), b -> {
            Minecraft mc = Minecraft.getInstance();
            CloudStatus cur = mc.options.cloudStatus().get();
            CloudStatus next = switch (cur) {
                case OFF -> CloudStatus.FAST;
                case FAST -> CloudStatus.FANCY;
                default -> CloudStatus.OFF;
            };
            mc.options.cloudStatus().set(next);
            mc.options.save();
            b.setMessage(label("skylite.menu.cloud3d", cloudStatusText()));
        }));
    }

    // ---------- chữ ----------

    private static Component label(String key, Component value) {
        return Component.translatable(key).append(": ").append(value);
    }

    private static Component onOff(boolean on) {
        return on
                ? Component.translatable("skylite.on").withStyle(ChatFormatting.GREEN)
                : Component.translatable("skylite.off").withStyle(ChatFormatting.RED);
    }

    private Component heightText() {
        return cfg.cloudHeight <= 0f
                ? Component.translatable("skylite.vanilla")
                : Component.literal(String.valueOf((int) cfg.cloudHeight));
    }

    private static Component cloudStatusText() {
        CloudStatus cur = Minecraft.getInstance().options.cloudStatus().get();
        return switch (cur) {
            case OFF -> Component.translatable("skylite.off").withStyle(ChatFormatting.RED);
            case FAST -> Component.translatable("skylite.cloud.fast");
            default -> Component.translatable("skylite.cloud.fancy").withStyle(ChatFormatting.GREEN);
        };
    }

    private static int nearest(float[] values, float v) {
        int best = 0;
        for (int i = 1; i < values.length; i++) {
            if (Math.abs(values[i] - v) < Math.abs(values[best] - v)) {
                best = i;
            }
        }
        return best;
    }
}
