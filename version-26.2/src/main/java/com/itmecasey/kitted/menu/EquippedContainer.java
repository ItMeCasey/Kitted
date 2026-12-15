package com.itmecasey.kitted.menu;

import java.util.List;
import java.util.function.Supplier;

import com.itmecasey.kitted.storage.KittedInventory;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A menu's view of some places of a player's {@link KittedInventory}. The inventory is asked for every time, because a
 * sync from the server replaces the object on the client.
 */
public final class EquippedContainer implements Container {
    public record Place(Identifier slotId, int index) {
    }

    private final List<Place> places;
    private final Supplier<KittedInventory> inventory;

    public EquippedContainer(List<Place> places, Supplier<KittedInventory> inventory) {
        this.places = List.copyOf(places);
        this.inventory = inventory;
    }

    @Override
    public int getContainerSize() {
        return places.size();
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < places.size(); i++) if (!getItem(i).isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        Place place = places.get(slot);
        return inventory.get().get(place.slotId(), place.index());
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
        Place place = places.get(slot);
        inventory.get().set(place.slotId(), place.index(), stack);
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
        for (int i = 0; i < places.size(); i++) setItem(i, ItemStack.EMPTY);
    }
}
