package com.itmecasey.kitted.storage;

import java.util.Collection;
import java.util.function.Consumer;

import com.itmecasey.kitted.menu.KittedSlots;
import com.itmecasey.kitted.net.SlotsPayload;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.script.ScriptHooks;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * What happens on the server around a player's equipment: tick, death, login and reload, a toggle request. The loader
 * calls these from its events and says how a change reaches the clients.
 */
public final class StorageLogic {
    private StorageLogic() {
    }

    /** Login and datapack reload, after tags are loaded. */
    public static void onDatapackSync(ServerPlayer player, Consumer<SlotsPayload> sendSlots) {
        KittedSlots.invalidate();
        sendSlots.accept(new SlotsPayload(SlotRegistry.visible()));
        reclaim(player);
        // Tags, and with them behaviors, may have changed.
        KittedStore.of(player).tracker().invalidate();
    }

    public static void reclaim(ServerPlayer player) {
        KittedInventory inventory = KittedStore.of(player);
        for (ItemStack stack : SlotRules.reclaim(inventory)) {
            // Into the inventory, and whatever does not fit is dropped at the player's feet. Not a plain add: for a
            // creative player that deletes what finds no room.
            Inventory own = player.getInventory();
            if (own.getFreeSlot() >= 0 || own.getSlotWithRemainingSpace(stack) >= 0) own.add(stack);
            if (!stack.isEmpty()) com.itmecasey.kitted.compat.McCompat.drop(player, stack);
        }
    }

    public static void tick(ServerPlayer player, Consumer<ServerPlayer> sync) {
        KittedInventory inventory = KittedStore.of(player);
        float saved = inventory.health();
        boolean full = player.getHealth() >= player.getMaxHealth();
        update(player, inventory, sync);
        // Health is read from the save before the modifiers are back, which cuts it to the base maximum.
        if (inventory.firstLook() && full && saved > player.getHealth() && player.isAlive()) {
            player.setHealth(Math.min(saved, player.getMaxHealth()));
        }
        inventory.setHealth(player.isAlive() ? player.getHealth() : 0);
        if (player.isAlive()) EquipmentTracker.tick(player, inventory);
    }

    public static void update(ServerPlayer player, KittedInventory inventory, Consumer<ServerPlayer> sync) {
        if (inventory.tracker().update(player, inventory)) sync.accept(player);
    }

    /** Adds the worn clothing and accessories to a death's drops, unless keepInventory is on. */
    public static void addDeathDrops(ServerPlayer player, Collection<ItemEntity> drops, Consumer<ServerPlayer> sync) {
        ServerLevel level = (ServerLevel) player.level();
        if (level.getGameRules().get(GameRules.KEEP_INVENTORY)) return;
        KittedInventory inventory = KittedStore.of(player);
        for (ItemStack stack : SlotRules.takeDeathDrops(inventory)) {
            ItemEntity item = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), stack);
            item.setDefaultPickUpDelay();
            drops.add(item);
        }
        // Now, not at the next tick: an instant respawn would skip the unequip events.
        update(player, inventory, sync);
    }

    /** After a death's respawn the saved health means nothing. */
    public static void forgetHealth(Player respawned) {
        KittedStore.of(respawned).setHealth(0);
    }

    /** Applies a toggle request, tells scripts which parts changed, and syncs. */
    public static void toggle(ServerPlayer player, VisualTogglePayload payload, Consumer<ServerPlayer> sync) {
        KittedInventory inventory = KittedStore.of(player);
        int before = inventory.visualModeMask();
        if (!payload.apply(inventory)) return;
        for (BodyPart part : BodyPart.values()) {
            if (VisualModeMask.get(before, part) != VisualModeMask.get(inventory.visualModeMask(), part)) {
                ScriptHooks.fire("visual", player, part.clothingSlotId(), 0, ItemStack.EMPTY);
            }
        }
        sync.accept(player);
    }
}
