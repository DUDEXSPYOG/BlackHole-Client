package com.dudex.blackholeclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

final class Draw {
    static final ResourceLocation WALL = new ResourceLocation("blackholeclient", "wall.jpg");

    private Draw() {
    }

    static void box(int x, int y, int width, int height, int back, int edge) {
        Gui.drawRect(x, y, x + width, y + height, back);
        Gui.drawRect(x, y, x + width, y + 1, edge);
        Gui.drawRect(x, y + height - 1, x + width, y + height, edge);
        Gui.drawRect(x, y, x + 1, y + height, edge);
        Gui.drawRect(x + width - 1, y, x + width, y + height, edge);
    }

    /** The wallpaper, cut to fill the screen, then darkened */
    static void wallpaper(int width, int height) {
        float imageW = 1344f;
        float imageH = 756f;
        float scale = Math.max(width / imageW, height / imageH);
        int w = (int) Math.ceil(imageW * scale);
        int h = (int) Math.ceil(imageH * scale);
        Minecraft.getMinecraft().getTextureManager().bindTexture(WALL);
        GlStateManager.color(1f, 1f, 1f, 1f);
        Gui.drawModalRectWithCustomSizedTexture((width - w) / 2, (height - h) / 2, 0f, 0f, w, h, w, h);
        Gui.drawRect(0, 0, width, height, 0x80000000);
    }

    static void logo(int centerX, int centerY, int size, float alpha, float angle) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(Logo.texture());
        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX, centerY, 0f);
        GlStateManager.rotate(angle, 0f, 0f, 1f);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1f, 1f, 1f, alpha);
        Gui.drawModalRectWithCustomSizedTexture(-size / 2, -size / 2, 0f, 0f, size, size, size, size);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    static void bigText(FontRenderer font, String text, int centerX, int y, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX, y, 0f);
        GlStateManager.scale(scale, scale, 1f);
        font.drawStringWithShadow(text, -font.getStringWidth(text) / 2f, 0f, 0xFFFFFF);
        GlStateManager.popMatrix();
    }
}
