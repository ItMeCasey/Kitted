package com.itmecasey.kitted.fabric;

import com.itmecasey.kitted.menu.PopoverState;
import com.itmecasey.kitted.net.KittedNet;
import com.itmecasey.kitted.saved.EquipmentSync;
import com.itmecasey.kitted.slot.SlotReloader;
import com.itmecasey.kitted.storage.KittedStore;
import com.itmecasey.kitted.storage.StorageLogic;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;

/** Fabric's events, passed on to the shared rules in {@link StorageLogic}. */
public final class FabricEvents {
    private FabricEvents() {
    }

    /** The slot loader, with the id Fabric orders reload listeners by. */
    private static final class IdentifiedSlotReloader extends SlotReloader implements IdentifiableResourceReloadListener {
        @Override
        public ResourceLocation getFabricId() {
            return ResourceLocation.fromNamespaceAndPath(KittedFabric.ID, "accessory_slots");
        }
    }

    public static void register() {
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new IdentifiedSlotReloader());
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register(
                (player, joined) -> StorageLogic.onDatapackSync(player, slots -> KittedNet.toPlayer(player, slots)));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) StorageLogic.tick(player, EquipmentSync::send);
        });
        ServerPlayerEvents.COPY_FROM.register((original, respawned, alive) -> {
            // The equipment is kept by UUID, so it is the same object for the new body, which has no modifiers yet.
            KittedStore.of(respawned).resetTracker();
            if (!alive) StorageLogic.forgetHealth(respawned);
        });

        // The client needs a player's equipment at these moments, and when it starts to see another player.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendOwn(handler.getPlayer()));
        ServerPlayerEvents.AFTER_RESPAWN.register((original, respawned, alive) -> sendOwn(respawned));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> sendOwn(player));
        EntityTrackingEvents.START_TRACKING.register((tracked, viewer) -> {
            if (tracked instanceof ServerPlayer target) EquipmentSync.sendTo(viewer, target);
        });
        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> PopoverState.forget(handler.getPlayer().getUUID()));
    }

    private static void sendOwn(ServerPlayer player) {
        EquipmentSync.sendTo(player, player);
    }
}
