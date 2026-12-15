package com.itmecasey.kitted.forge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

/** Forge has no attachment sync: these send a player's equipment to whoever should see it. */
public final class ForgeSync {
    private ForgeSync() {
    }

    /** A change: to the player and everyone tracking them. */
    public static void send(ServerPlayer player) {
        if (player.connection == null) return;
        ForgeNetwork.CHANNEL.send(new EquipmentMessage(player.getUUID(), ForgeStore.of(player)),
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(player));
    }

    /** One player's equipment, to one player: at login, a respawn, a dimension change, or when they start tracking. */
    public static void sendTo(ServerPlayer to, ServerPlayer about) {
        ForgeNetwork.toPlayer(to, new EquipmentMessage(about.getUUID(), ForgeStore.of(about)));
    }
}
