package com.itmecasey.kitted.neoforge.dev;

import com.itmecasey.kitted.dev.Dev;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.neoforged.neoforge.client.ClientHooks;

/** The client half of the dev hooks, kept apart so that a server never loads client classes through it. */
final class NeoForgeDevClient {
    private NeoForgeDevClient() {
    }

    static Dev.ClientPlatform create() {
        return (Screen screen, MouseButtonEvent event) -> {
            if (!ClientHooks.onScreenMouseClickedPre(screen, event, false)) {
                boolean handled = screen.mouseClicked(event, false);
                ClientHooks.onScreenMouseClickedPost(screen, event, false, handled);
            }
            if (!ClientHooks.onScreenMouseReleasedPre(screen, event)) {
                boolean handled = screen.mouseReleased(event);
                ClientHooks.onScreenMouseReleasedPost(screen, event, handled);
            }
        };
    }
}
