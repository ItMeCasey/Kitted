package com.itmecasey.kitted.neoforge;

import com.itmecasey.kitted.menu.KittedMenu;
import com.itmecasey.kitted.net.SlotsPayload;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.storage.EquipmentTracker;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.storage.SlotRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class StorageEvents {
    private StorageEvents() {
    }

    static void register() {
        // Login and datapack reload, both after tags are loaded.
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.getRelevantPlayers().forEach(player -> {
            // An open menu was built for the old slots.
            if (player.containerMenu instanceof KittedMenu) player.closeContainer();
            PacketDistributor.sendToPlayer(player, new SlotsPayload(SlotRegistry.all()));
            reclaim(player);
            // Tags, and with them behaviors, may have changed.
            player.getData(KittedAttachments.INVENTORY).tracker().invalidate();
        }));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) tick(player);
        });
        // Early, so that gravestone mods see these drops too.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, StorageEvents::onDrops);
    }

    public static void reclaim(ServerPlayer player) {
        player.getExistingData(KittedAttachments.INVENTORY).ifPresent(inventory -> {
            for (ItemStack stack : SlotRules.reclaim(inventory)) {
                // Into the inventory, and whatever does not fit is dropped at the player's feet.
                if (!player.getInventory().add(stack)) player.drop(stack, false);
            }
        });
    }

    private static void tick(ServerPlayer player) {
        KittedInventory inventory = player.getData(KittedAttachments.INVENTORY);
        update(player, inventory);
        if (player.isAlive()) EquipmentTracker.tick(player, inventory);
    }

    private static void update(ServerPlayer player, KittedInventory inventory) {
        if (inventory.tracker().update(player, inventory)) player.syncData(KittedAttachments.INVENTORY);
    }

    private static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = (ServerLevel) player.level();
        if (level.getGameRules().get(GameRules.KEEP_INVENTORY)) return;
        player.getExistingData(KittedAttachments.INVENTORY).ifPresent(inventory -> {
            for (ItemStack stack : SlotRules.takeDeathDrops(inventory)) {
                ItemEntity item = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), stack);
                item.setDefaultPickUpDelay();
                event.getDrops().add(item);
            }
            // Now, not at the next tick: an instant respawn would skip the unequip events.
            update(player, inventory);
        });
    }
}
