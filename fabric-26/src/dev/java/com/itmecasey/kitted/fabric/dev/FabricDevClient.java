package com.itmecasey.kitted.fabric.dev;

import com.itmecasey.kitted.dev.Dev;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** The client half of the dev hooks, kept apart so that a server never loads client classes through it. */
final class FabricDevClient {
    private FabricDevClient() {
    }

    static Dev.ClientPlatform create() {
        return (Screen screen, MouseButtonEvent event) -> {
            // The events the mouse handler fires around a click, in its order.
            if (ScreenMouseEvents.allowMouseClick(screen).invoker().allowMouseClick(screen, event)) {
                screen.mouseClicked(event, false);
            }
            if (ScreenMouseEvents.allowMouseRelease(screen).invoker().allowMouseRelease(screen, event)) {
                screen.mouseReleased(event);
            }
        };
    }
}
