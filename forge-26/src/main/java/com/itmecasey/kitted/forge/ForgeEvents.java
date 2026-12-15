package com.itmecasey.kitted.forge;

import com.itmecasey.kitted.menu.PopoverState;
import com.itmecasey.kitted.net.KittedNet;
import com.itmecasey.kitted.saved.EquipmentSync;
import com.itmecasey.kitted.slot.SlotReloader;
import com.itmecasey.kitted.storage.KittedStore;
import com.itmecasey.kitted.storage.StorageLogic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;

/** Forge's events, passed on to the shared rules in {@link StorageLogic}. */
public final class ForgeEvents {
    private ForgeEvents() {
    }

    public static void register() {
        AddReloadListenerEvent.BUS.addListener((AddReloadListenerEvent event) -> event.addListener(new SlotReloader()));
        OnDatapackSyncEvent.BUS.addListener((OnDatapackSyncEvent event) -> event.getPlayers().forEach(
                player -> StorageLogic.onDatapackSync(player, slots -> KittedNet.toPlayer(player, slots))));

        TickEvent.PlayerTickEvent.Post.BUS.addListener((TickEvent.PlayerTickEvent.Post event) -> {
            if (event.player() instanceof ServerPlayer player) StorageLogic.tick(player, EquipmentSync::send);
        });
        // Early, so that gravestone mods see these drops too.
        LivingDropsEvent.BUS.addListener(Priority.HIGH, (LivingDropsEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                StorageLogic.addDeathDrops(player, event.getDrops(), EquipmentSync::send);
            }
            return false;
        });
        PlayerEvent.Clone.BUS.addListener(Priority.LOWEST, (PlayerEvent.Clone event) -> {
            // The equipment is kept by UUID, so it is the same object for the new body, which has no modifiers yet.
            KittedStore.of(event.getEntity()).resetTracker();
            if (event.isWasDeath()) StorageLogic.forgetHealth(event.getEntity());
        });

        // The client needs a player's equipment at these moments, and when it starts to see another player.
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> sendOwn(event.getEntity()));
        PlayerEvent.PlayerRespawnEvent.BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> sendOwn(event.getEntity()));
        PlayerEvent.PlayerChangedDimensionEvent.BUS.addListener(
                (PlayerEvent.PlayerChangedDimensionEvent event) -> sendOwn(event.getEntity()));
        PlayerEvent.StartTracking.BUS.addListener((PlayerEvent.StartTracking event) -> {
            if (event.getEntity() instanceof ServerPlayer tracker && event.getTarget() instanceof ServerPlayer target) {
                EquipmentSync.sendTo(tracker, target);
            }
        });
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener(
                (PlayerEvent.PlayerLoggedOutEvent event) -> PopoverState.forget(event.getEntity().getUUID()));
    }

    private static void sendOwn(net.minecraft.world.entity.player.Player player) {
        if (player instanceof ServerPlayer serverPlayer) EquipmentSync.sendTo(serverPlayer, serverPlayer);
    }
}
