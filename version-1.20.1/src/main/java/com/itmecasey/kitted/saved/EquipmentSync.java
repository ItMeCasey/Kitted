package com.itmecasey.kitted.saved;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** For loaders that keep equipment in saved data: these send a player's equipment to whoever should see it. */
public final class EquipmentSync {
    private EquipmentSync() {
    }

    /** A change: to the player and to everyone around them. */
    public static void send(ServerPlayer player) {
        if (player.connection == null) return;
        EquipmentPayload payload = new EquipmentPayload(player.getUUID(), SavedStore.of(player));
        BarelyCorePayloads.sendToPlayer(player, payload);
        if (player.level() instanceof ServerLevel level) BarelyCorePayloads.sendToTracking(level, player.blockPosition(), payload);
    }

    /** One player's equipment, to one player: at login, a respawn, a dimension change, or when they start tracking. */
    public static void sendTo(ServerPlayer to, ServerPlayer about) {
        if (to.connection == null) return;
        BarelyCorePayloads.sendToPlayer(to, new EquipmentPayload(about.getUUID(), SavedStore.of(about)));
    }
}
