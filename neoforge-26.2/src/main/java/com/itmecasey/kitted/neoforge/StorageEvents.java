package com.itmecasey.kitted.neoforge;

import com.itmecasey.kitted.menu.KittedSlots;
import com.itmecasey.kitted.menu.PopoverState;
import com.itmecasey.kitted.net.SlotsPayload;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.storage.EquipmentTracker;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.storage.SlotRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class StorageEvents {
    private StorageEvents() {
    }

    static void register() {
        // Login and datapack reload, both after tags are loaded.
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.getRelevantPlayers().forEach(player -> {
            KittedSlots.invalidate();
            PacketDistributor.sendToPlayer(player, new SlotsPayload(SlotRegistry.visible()));
            reclaim(player);
            // Tags, and with them behaviors, may have changed.
            player.getData(KittedAttachments.INVENTORY).tracker().invalidate();
        }));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> PopoverState.forget(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) tick(player);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlayerEvent.Clone event) -> {
            if (event.isWasDeath()) {
                event.getEntity().getExistingData(KittedAttachments.INVENTORY).ifPresent(inventory -> inventory.setHealth(0));
            }
        });
        // Early, so that gravestone mods see these drops too.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, StorageEvents::onDrops);
    }

    public static void reclaim(ServerPlayer player) {
        player.getExistingData(KittedAttachments.INVENTORY).ifPresent(inventory -> {
            for (ItemStack stack : SlotRules.reclaim(inventory)) {
                // Into the inventory, and whatever does not fit is dropped at the player's feet. Not a plain add: for a
                // creative player that deletes what finds no room.
                Inventory own = player.getInventory();
                if (own.getFreeSlot() >= 0 || own.getSlotWithRemainingSpace(stack) >= 0) own.add(stack);
                if (!stack.isEmpty()) player.drop(stack, false);
            }
        });
    }

    private static void tick(ServerPlayer player) {
        KittedInventory inventory = player.getData(KittedAttachments.INVENTORY);
        float saved = inventory.health();
        boolean full = player.getHealth() >= player.getMaxHealth();
        update(player, inventory);
        // Health is read from the save before the modifiers are back, which cuts it to the base maximum.
        if (inventory.firstLook() && full && saved > player.getHealth() && player.isAlive()) {
            player.setHealth(Math.min(saved, player.getMaxHealth()));
        }
        inventory.setHealth(player.isAlive() ? player.getHealth() : 0);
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
