package com.itmecasey.kitted.compat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;

/** Client calls that differ between Minecraft versions (the dev tools use them). One copy per version family. */
public final class ClientCompat {
    private ClientCompat() {
    }

    public static Screen screen(Minecraft mc) {
        return mc.screen;
    }

    public static void setScreen(Minecraft mc, Screen screen) {
        mc.setScreen(screen);
    }

    public static Overlay overlay(Minecraft mc) {
        return mc.getOverlay();
    }

    public static void clearToasts(Minecraft mc) {
        mc.getToasts().clear();
    }

    public static void clearChat(Minecraft mc) {
        mc.gui.getChat().clearMessages(false);
    }

    public static RenderTarget mainTarget(Minecraft mc) {
        return mc.getMainRenderTarget();
    }
}
