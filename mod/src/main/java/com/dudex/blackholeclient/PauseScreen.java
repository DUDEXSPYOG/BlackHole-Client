package com.dudex.blackholeclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiControls;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenResourcePacks;
import net.minecraft.client.gui.GuiShareToLan;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraftforge.fml.client.GuiModList;

import java.io.IOException;

public class PauseScreen extends GuiScreen {
    private int top;

    @Override
    public void initGui() {
        buttonList.clear();
        top = Math.max(0, (height - 240) / 2);
        int x = width / 2 - 100;
        buttonList.add(new BButton(0, x, top + 34, 200, 24, "> RESUME GAME"));
        String[] names = {"MODS & SETTINGS", "CONTROLS", "GAME OPTIONS", "RESOURCE PACKS", "OPEN TO LAN"};
        for (int i = 0; i < names.length; i++) {
            buttonList.add(new BButton(i + 1, x, top + 62 + i * 22, 200, 19, names[i]));
        }
        // only a single player world that is not shared yet can be opened to LAN
        ((GuiButton) buttonList.get(5)).enabled =
                mc.isSingleplayer() && !mc.getIntegratedServer().getPublic();
        String leave = mc.isIntegratedServerRunning() ? "SAVE AND QUIT TO TITLE" : "DISCONNECT";
        buttonList.add(new BButton(6, x, top + 176, 200, 24, leave, true));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case 0:
                mc.displayGuiScreen(null);
                mc.setIngameFocus();
                break;
            case 1:
                mc.displayGuiScreen(new GuiModList(this));
                break;
            case 2:
                mc.displayGuiScreen(new GuiControls(this, mc.gameSettings));
                break;
            case 3:
                mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
                break;
            case 4:
                mc.displayGuiScreen(new GuiScreenResourcePacks(this));
                break;
            case 5:
                mc.displayGuiScreen(new GuiShareToLan(this));
                break;
            case 6:
                leaveWorld(button);
                break;
            default:
                break;
        }
    }

    private void leaveWorld(GuiButton button) {
        boolean local = mc.isIntegratedServerRunning();
        button.enabled = false;
        mc.theWorld.sendQuittingDisconnectingPacket();
        mc.loadWorld((WorldClient) null);
        if (local) {
            mc.displayGuiScreen(new GuiMainMenu());
        } else {
            mc.displayGuiScreen(new GuiMultiplayer(new GuiMainMenu()));
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawGradientRect(0, 0, width, height, 0xA0000008, 0xD0000000);
        float angle = (System.currentTimeMillis() % 36000L) / 100f;
        Draw.logo(width / 2, top + 118, 230, 0.22f, angle);
        drawCenteredString(fontRendererObj, "GAME PAUSED - MINECRAFT 1.8.9", width / 2, top + 8, 0xFFFFFF);

        String where;
        if (mc.isIntegratedServerRunning()) {
            where = "Singleplayer";
        } else if (mc.getCurrentServerData() != null) {
            where = mc.getCurrentServerData().serverIP;
        } else {
            where = "Multiplayer";
        }
        long minutes = BlackholeClient.joined == 0L ? 0L
                : (System.currentTimeMillis() - BlackholeClient.joined) / 60000L;
        String info = where + "  |  FPS: " + Minecraft.getDebugFPS()
                + "  |  " + minutes / 60 + "h " + minutes % 60 + "m";
        drawCenteredString(fontRendererObj, info, width / 2, top + 21, 0xCDD0DA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
