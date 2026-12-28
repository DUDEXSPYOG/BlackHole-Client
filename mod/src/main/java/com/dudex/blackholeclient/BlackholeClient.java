package com.dudex.blackholeclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid = "blackholeclient", name = "Blackhole Client", version = "1.5.0",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class BlackholeClient {
    /** When the current world was joined, 0 outside a world */
    static long joined = 0L;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (event.gui == null) return;
        if (event.gui.getClass() == GuiMainMenu.class) {
            event.gui = new TitleScreen();
        } else if (event.gui.getClass() == GuiIngameMenu.class) {
            event.gui = new PauseScreen();
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (Minecraft.getMinecraft().theWorld == null) {
            joined = 0L;
        } else if (joined == 0L) {
            joined = System.currentTimeMillis();
        }
    }
}
