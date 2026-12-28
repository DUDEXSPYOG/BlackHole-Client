package com.dudex.blackholeclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

/** A dark, see-through button. Red ones leave the world. */
class BButton extends GuiButton {
    private final boolean red;

    BButton(int id, int x, int y, int width, int height, String text) {
        this(id, x, y, width, height, text, false);
    }

    BButton(int id, int x, int y, int width, int height, String text, boolean red) {
        super(id, x, y, width, height, text);
        this.red = red;
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!visible) return;
        hovered = mouseX >= xPosition && mouseY >= yPosition
                && mouseX < xPosition + width && mouseY < yPosition + height;
        int back = red ? (hovered ? 0xF06A1C24 : 0xE04A1418) : (hovered ? 0xF02B2C38 : 0xD0121218);
        int edge = red ? 0xFFE8545E : (hovered ? 0xFFFFFFFF : 0x50FFFFFF);
        Draw.box(xPosition, yPosition, width, height, back, edge);
        drawCenteredString(mc.fontRendererObj, displayString, xPosition + width / 2,
                yPosition + (height - 8) / 2, enabled ? 0xFFFFFF : 0x808080);
    }
}
