package com.itmecasey.kitted.forge.dev;

import com.itmecasey.kitted.dev.Dev;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraftforge.client.event.ScreenEvent;

/** The client half of the dev hooks, kept apart so that a server never loads client classes through it. */
final class ForgeDevClient {
    private ForgeDevClient() {
    }

    static Dev.ClientPlatform create() {
        return (Screen screen, MouseButtonEvent event) -> {
            // The events the mouse handler fires around a click, in its order.
            if (!ScreenEvent.MouseButtonPressed.Pre.BUS.post(
                    new ScreenEvent.MouseButtonPressed.Pre(screen, event.x(), event.y(), event))) {
                screen.mouseClicked(event, false);
            }
            if (!ScreenEvent.MouseButtonReleased.Pre.BUS.post(
                    new ScreenEvent.MouseButtonReleased.Pre(screen, event.x(), event.y(), event.button()))) {
                screen.mouseReleased(event);
            }
        };
    }
}
