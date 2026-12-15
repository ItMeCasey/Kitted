package com.itmecasey.kitted.neoforge;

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

public final class StorageEvents {
    private StorageEvents() {
    }

    static void register() {
        // Login and datapack reload, both after tags are loaded.
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.getRelevantPlayers().forEach(StorageEvents::reclaim));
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
        });
    }
}
