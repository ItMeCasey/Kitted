package com.itmecasey.kitted.compat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.Overlay;

/** Client calls that differ between the 26.x versions (the dev tools use them). One copy per version, in version-26.3. */
public final class ClientCompat {
    private ClientCompat() {
    }

    public static Screen screen(Minecraft mc) {
        return mc.gui.screen();
    }

    public static void setScreen(Minecraft mc, Screen screen) {
        mc.gui.setScreen(screen);
    }

    public static Overlay overlay(Minecraft mc) {
        return mc.gui.overlay();
    }

    public static void clearToasts(Minecraft mc) {
        mc.gui.toastManager().clear();
    }

    public static void clearChat(Minecraft mc) {
        mc.gui.hud.getChat().clearMessages(false);
    }

    public static RenderTarget mainTarget(Minecraft mc) {
        return mc.gameRenderer.mainRenderTarget();
    }
}
