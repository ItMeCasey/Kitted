package com.itmecasey.kitted.neoforge;

import com.itmecasey.kitted.menu.PopoverState;
import com.itmecasey.kitted.net.SlotsPayload;
import com.itmecasey.kitted.storage.StorageLogic;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** NeoForge's events, passed on to the shared rules in {@link StorageLogic}. */
public final class StorageEvents {
    private StorageEvents() {
    }

    /** NeoForge syncs the attachment itself. */
    public static void sync(ServerPlayer player) {
        player.syncData(KittedAttachments.INVENTORY);
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.getRelevantPlayers().forEach(
                player -> StorageLogic.onDatapackSync(player, slots -> PacketDistributor.sendToPlayer(player, slots))));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> PopoverState.forget(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) StorageLogic.tick(player, StorageEvents::sync);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlayerEvent.Clone event) -> {
            if (event.isWasDeath()) StorageLogic.forgetHealth(event.getEntity());
        });
        // Early, so that gravestone mods see these drops too.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (LivingDropsEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                StorageLogic.addDeathDrops(player, event.getDrops(), StorageEvents::sync);
            }
        });
    }

    public static void reclaim(ServerPlayer player) {
        StorageLogic.reclaim(player);
    }
}
