package com.itmecasey.kitted.menu;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.world.entity.player.Player;

/** Server side: which players have the popover open, so that shift click knows where to send items. */
public final class PopoverState {
    private static final Set<UUID> OPEN = ConcurrentHashMap.newKeySet();

    private PopoverState() {
    }

    public static void set(Player player, boolean open) {
        if (open) OPEN.add(player.getUUID());
        else OPEN.remove(player.getUUID());
    }

    public static boolean isOpen(Player player) {
        return OPEN.contains(player.getUUID());
    }

    public static void forget(UUID player) {
        OPEN.remove(player);
    }
}
