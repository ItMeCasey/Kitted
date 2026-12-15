package com.itmecasey.kitted.saved;

import com.itmecasey.kitted.storage.KittedInventory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;

/** Where equipment lives where a loader has no data attachments (Forge, Fabric): saved data on the server, the synced copy on the client. */
public final class SavedStore {
    private SavedStore() {
    }

    public static KittedInventory of(Player player) {
        if (player.level().isClientSide()) return ClientEquipment.of(player.getUUID());
        MinecraftServer server = player.level().getServer();
        return PlayerEquipmentData.of(server).get(player.getUUID(), server.registryAccess());
    }
}
