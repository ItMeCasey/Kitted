package com.itmecasey.kitted.neoforge.dev;

import com.itmecasey.kitted.dev.Dev;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.ClientHooks;

/** The client half of the dev hooks, kept apart so that a server never loads client classes through it. */
final class NeoForgeDevClient {
    private NeoForgeDevClient() {
    }

    static Dev.ClientPlatform create() {
        return (Screen screen, double x, double y, int button, int modifiers) -> {
            if (modifiers != 0 && screen instanceof AbstractContainerScreen<?> container) {
                // Whether shift is held is read from the keyboard, which a test does not touch: send the shift click itself.
                for (Slot slot : container.getMenu().slots) {
                    int sx = container.leftPos + slot.x;
                    int sy = container.topPos + slot.y;
                    if (slot.isActive() && x >= sx && x < sx + 16 && y >= sy && y < sy + 16) {
                        Minecraft mc = Minecraft.getInstance();
                        mc.gameMode.handleInventoryMouseClick(container.getMenu().containerId, slot.index, button,
                                ClickType.QUICK_MOVE, mc.player);
                        return;
                    }
                }
                return;
            }
            if (!ClientHooks.onScreenMouseClickedPre(screen, x, y, button)) {
                boolean handled = screen.mouseClicked(x, y, button);
                ClientHooks.onScreenMouseClickedPost(screen, x, y, button, handled);
            }
            if (!ClientHooks.onScreenMouseReleasedPre(screen, x, y, button)) {
                boolean handled = screen.mouseReleased(x, y, button);
                ClientHooks.onScreenMouseReleasedPost(screen, x, y, button, handled);
            }
        };
    }
}
