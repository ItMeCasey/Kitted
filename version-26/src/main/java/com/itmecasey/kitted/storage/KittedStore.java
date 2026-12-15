package com.itmecasey.kitted.storage;

import java.util.function.Function;

import net.minecraft.world.entity.player.Player;

/** Where a player's {@link KittedInventory} is kept. The loader says how: NeoForge uses a data attachment. */
public final class KittedStore {
    private static volatile Function<Player, KittedInventory> provider = player -> {
        throw new IllegalStateException("The loader has not said where equipment is kept");
    };

    private KittedStore() {
    }

    public static void provider(Function<Player, KittedInventory> value) {
        provider = value;
    }

    /** The player's equipment on this side (the server's own, or the client's copy). */
    public static KittedInventory of(Player player) {
        return provider.apply(player);
    }
}
