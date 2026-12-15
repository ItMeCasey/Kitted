package com.itmecasey.kitted.menu;

import java.util.List;
import java.util.function.Supplier;

import com.itmecasey.kitted.storage.KittedInventory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The popover's view of a player's {@link KittedInventory}: a fixed number of places, the first few for clothing and the
 * rest for whatever accessory slots exist right now. Which place a number means is asked every time, because slots change
 * with datapacks and a sync replaces the inventory object on the client.
 */
public final class EquippedContainer implements Container {
    public record Place(ResourceLocation slotId, int index) {
    }

    private final Supplier<List<Place>> places;
    private final Supplier<KittedInventory> inventory;

    public EquippedContainer(Supplier<List<Place>> places, Supplier<KittedInventory> inventory) {
        this.places = places;
        this.inventory = inventory;
    }

    @Override
    public int getContainerSize() {
        return KittedSlots.COUNT;
    }

    private Place place(int slot) {
        List<Place> all = places.get();
        return slot < all.size() ? all.get(slot) : null;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < KittedSlots.COUNT; i++) if (!getItem(i).isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        Place place = place(slot);
        return place == null ? ItemStack.EMPTY : inventory.get().get(place.slotId(), place.index());
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty() || count <= 0) return ItemStack.EMPTY;
        ItemStack taken = stack.split(count);
        if (stack.isEmpty()) setItem(slot, ItemStack.EMPTY);
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        setItem(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        Place place = place(slot);
        if (place != null) inventory.get().set(place.slotId(), place.index(), stack);
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < KittedSlots.COUNT; i++) setItem(i, ItemStack.EMPTY);
    }
}
