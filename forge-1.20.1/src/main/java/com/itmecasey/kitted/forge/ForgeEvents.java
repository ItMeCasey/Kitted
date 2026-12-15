package com.itmecasey.kitted.forge;

import com.itmecasey.kitted.menu.PopoverState;
import com.itmecasey.kitted.net.KittedNet;
import com.itmecasey.kitted.saved.EquipmentSync;
import com.itmecasey.kitted.slot.SlotReloader;
import com.itmecasey.kitted.storage.KittedStore;
import com.itmecasey.kitted.storage.StorageLogic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;

/** Forge's events, passed on to the shared rules in {@link StorageLogic}. */
public final class ForgeEvents {
    private ForgeEvents() {
    }

    public static void register() {
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener((AddReloadListenerEvent event) -> event.addListener(new SlotReloader()));
        bus.addListener((OnDatapackSyncEvent event) -> (event.getPlayer() != null ? java.util.List.of(event.getPlayer()) : event.getPlayerList().getPlayers()).forEach(
                player -> StorageLogic.onDatapackSync(player, slots -> KittedNet.toPlayer(player, slots))));

        bus.addListener((TickEvent.PlayerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
                StorageLogic.tick(player, EquipmentSync::send);
            }
        });
        // Early, so that gravestone mods see these drops too.
        bus.addListener(EventPriority.HIGH, (LivingDropsEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                StorageLogic.addDeathDrops(player, event.getDrops(), EquipmentSync::send);
            }
        });
        bus.addListener(EventPriority.LOWEST, (PlayerEvent.Clone event) -> {
            // The equipment is kept by UUID, so it is the same object for the new body, which has no modifiers yet.
            KittedStore.of(event.getEntity()).resetTracker();
            if (event.isWasDeath()) StorageLogic.forgetHealth(event.getEntity());
        });

        // The client needs a player's equipment at these moments, and when it starts to see another player.
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> sendOwn(event.getEntity()));
        bus.addListener((PlayerEvent.PlayerRespawnEvent event) -> sendOwn(event.getEntity()));
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> sendOwn(event.getEntity()));
        bus.addListener((PlayerEvent.StartTracking event) -> {
            if (event.getEntity() instanceof ServerPlayer tracker && event.getTarget() instanceof ServerPlayer target) {
                EquipmentSync.sendTo(tracker, target);
            }
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> PopoverState.forget(event.getEntity().getUUID()));
    }

    private static void sendOwn(net.minecraft.world.entity.player.Player player) {
        if (player instanceof ServerPlayer serverPlayer) EquipmentSync.sendTo(serverPlayer, serverPlayer);
    }
}
