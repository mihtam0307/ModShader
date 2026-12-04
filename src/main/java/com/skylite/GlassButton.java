package com.skylite;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * [v0.7] Nút kiểu kính (Glass): nền trong mờ, viền sáng, vạch sáng ở cạnh trên.
 * Kế thừa Button nên bấm/phím/đọc màn hình vẫn như nút thường, chỉ đổi cách vẽ.
 */
public class GlassButton extends Button {
    private boolean selected;

    public GlassButton(int x, int y, int w, int h, Component message, OnPress onPress) {
        super(x, y, w, h, message, onPress, DEFAULT_NARRATION);
    }

    public GlassButton setSelected(boolean selected) {
        this.selected = selected;
        return this;
    }

    // 1.21.11: renderWidget bị final, nút phải override renderContents
    @Override
    public void renderContents(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        final int x = getX();
        final int y = getY();
        final int w = getWidth();
        final int h = getHeight();
        final boolean hot = isHoveredOrFocused();

        final boolean enabled = this.active;
        int fill = hot && enabled ? 0x55FFFFFF : 0x2CFFFFFF;
        if (selected && enabled) {
            fill = hot ? 0x6670C8FF : 0x4A58B8F0;
        }
        if (!enabled) {
            fill = 0x18FFFFFF;
        }
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, selected ? 0x88FFFFFF : 0x55FFFFFF);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x22000000);
        int border = selected ? 0xDD9FE8FF : (hot ? 0xAAFFFFFF : 0x66FFFFFF);
        if (!enabled) {
            border = 0x33FFFFFF;
        }
        g.renderOutline(x, y, w, h, border);

        g.drawCenteredString(Minecraft.getInstance().font, getMessage(), x + w / 2, y + (h - 8) / 2, enabled ? 0xFFFFFFFF : 0xFF808080);
    }
}
