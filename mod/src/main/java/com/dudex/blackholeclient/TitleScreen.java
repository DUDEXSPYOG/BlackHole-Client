package com.dudex.blackholeclient;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraftforge.fml.client.GuiModList;

import java.io.IOException;

public class TitleScreen extends GuiScreen {
    private static final int SERVER_ID = 100;
    private ServerList servers;
    private int top;

    @Override
    public void initGui() {
        buttonList.clear();
        top = Math.max(0, (height - 240) / 2);
        String[] names = {"SINGLEPLAYER", "MULTIPLAYER", "MODS & SETTINGS", "OPTIONS", "QUIT GAME"};
        for (int i = 0; i < names.length; i++) {
            buttonList.add(new BButton(i, width / 2 - 85, top + 96 + i * 22, 170, 19, names[i]));
        }
        // quick join for the first saved servers, then "+" for the full list
        servers = new ServerList(mc);
        int count = Math.min(4, servers.countServers());
        for (int i = 0; i < count; i++) {
            String name = servers.getServerData(i).serverName.trim();
            String letters = name.substring(0, Math.min(2, name.length())).toUpperCase();
            buttonList.add(new BButton(SERVER_ID + i, 6, top + 50 + i * 24, 22, 22, letters));
        }
        buttonList.add(new BButton(1, 6, top + 50 + count * 24, 22, 22, "+"));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id >= SERVER_ID) {
            ServerData data = servers.getServerData(button.id - SERVER_ID);
            mc.displayGuiScreen(new GuiConnecting(this, mc, data));
            return;
        }
        switch (button.id) {
            case 0:
                mc.displayGuiScreen(new GuiSelectWorld(this));
                break;
            case 1:
                mc.displayGuiScreen(new GuiMultiplayer(this));
                break;
            case 2:
                mc.displayGuiScreen(new GuiModList(this));
                break;
            case 3:
                mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
                break;
            case 4:
                mc.shutdown();
                break;
            default:
                break;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Draw.wallpaper(width, height);
        Draw.logo(width / 2, top + 31, 82, 1f, 0f);
        Draw.bigText(fontRendererObj, "BLACKHOLE CLIENT", width / 2, top + 62, 2f);
        drawCenteredString(fontRendererObj, "MINECRAFT 1.8.9 - MOBILE JAVA EDITION", width / 2, top + 82, 0xAAAEB8);

        String user = mc.getSession().getUsername();
        int box = fontRendererObj.getStringWidth(user) + 14;
        Draw.box(width - box - 6, 6, box, 18, 0xD0121218, 0x50FFFFFF);
        drawString(fontRendererObj, user, width - box + 1, 11, 0xFFFFFF);

        drawString(fontRendererObj, "Blackhole Client v1.5.0", 6, height - 21, 0xFFFFFF);
        drawString(fontRendererObj, "Not affiliated with Mojang Studios / Microsoft", 6, height - 11, 0x999999);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
