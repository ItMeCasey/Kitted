package com.itmecasey.kitted.storage;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.BiPredicate;

import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.RegistryOps;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * One player's clothing, accessories and visual mode. It is sparse and does not know slot sizes, so nothing is cut off
 * when a slot shrinks or disappears: {@link SlotRules#reclaim} hands such stacks back.
 */
public final class KittedInventory {
    /** A stack that was taken out, and where it was. */
    public record Removed(ResourceLocation slotId, int index, ItemStack stack) {
    }

    /** For syncing to clients. */
    public static final StreamCodec<RegistryFriendlyByteBuf, KittedInventory> STREAM_CODEC =
            StreamCodec.of(KittedInventory::write, KittedInventory::read);

    /** Visits every stored stack. */
    public interface Visitor {
        void accept(ResourceLocation slotId, int index, ItemStack stack);
    }

    private EquipmentTracker tracker = new EquipmentTracker();
    private final NavigableMap<ResourceLocation, NavigableMap<Integer, ItemStack>> slots = new TreeMap<>();
    private int visualModeMask = VisualModeMask.DEFAULT;
    /** The wearer's health at the last server tick, so that a login can give it back. */
    private float health;
    private boolean looked;

    public ItemStack get(ResourceLocation slotId, int index) {
        NavigableMap<Integer, ItemStack> stacks = slots.get(slotId);
        return stacks == null ? ItemStack.EMPTY : stacks.getOrDefault(index, ItemStack.EMPTY);
    }

    public void set(ResourceLocation slotId, int index, ItemStack stack) {
        Objects.requireNonNull(slotId, "slotId");
        if (index < 0) throw new IndexOutOfBoundsException(index);
        if (!stack.isEmpty()) {
            slots.computeIfAbsent(slotId, id -> new TreeMap<>()).put(index, stack);
            return;
        }
        NavigableMap<Integer, ItemStack> stacks = slots.get(slotId);
        if (stacks != null && stacks.remove(index) != null && stacks.isEmpty()) slots.remove(slotId);
    }

    /** {@code size} entries of one slot. The list cannot be changed, but its stacks are the stored ones. */
    public List<ItemStack> view(ResourceLocation slotId, int size) {
        return new AbstractList<>() {
            @Override
            public ItemStack get(int index) {
                return KittedInventory.this.get(slotId, Objects.checkIndex(index, size));
            }

            @Override
            public int size() {
                return size;
            }
        };
    }

    /** Takes out every stack that matches. */
    public List<Removed> removeIf(BiPredicate<ResourceLocation, Removed> test) {
        List<Removed> removed = new ArrayList<>();
        slots.forEach((slotId, stacks) -> stacks.forEach((index, stack) -> {
            Removed entry = new Removed(slotId, index, stack);
            if (!stack.isEmpty() && test.test(slotId, entry)) removed.add(entry);
        }));
        removed.forEach(entry -> set(entry.slotId(), entry.index(), ItemStack.EMPTY));
        return removed;
    }

    public void forEach(Visitor visitor) {
        slots.forEach((slotId, stacks) -> stacks.forEach((index, stack) -> {
            if (!stack.isEmpty()) visitor.accept(slotId, index, stack);
        }));
    }

    /** Server side bookkeeping that lives as long as this object; it is neither saved nor synced. */
    public EquipmentTracker tracker() {
        return tracker;
    }

    /**
     * For a loader that keeps this object while the player's body is replaced (a respawn): the new body has none of the
     * modifiers yet, so the next tracker update must apply them again, without equip events.
     */
    public void resetTracker() {
        tracker = new EquipmentTracker();
        looked = false;
    }

    /** Takes over another player's equipment, as a respawn does where the loader does not copy it itself. */
    public void copyFrom(KittedInventory other) {
        slots.clear();
        other.forEach((slotId, index, stack) -> set(slotId, index, stack.copy()));
        visualModeMask = other.visualModeMask;
        health = other.health;
    }

    public float health() {
        return health;
    }

    public void setHealth(float value) {
        health = value;
    }

    /** True the first time it is asked of this object, which is the first tick after a load. */
    public boolean firstLook() {
        boolean first = !looked;
        looked = true;
        return first;
    }

    public int visualModeMask() {
        return visualModeMask;
    }

    public void setVisualModeMask(int mask) {
        visualModeMask = VisualModeMask.sanitize(mask);
    }

    public boolean isDefault() {
        return visualModeMask == VisualModeMask.DEFAULT
                && slots.values().stream().allMatch(stacks -> stacks.values().stream().allMatch(ItemStack::isEmpty));
    }

    public void save(CompoundTag output, HolderLookup.Provider registries) {
        output.putInt("visual_mode_mask", visualModeMask);
        output.putFloat("health", health);
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ListTag list = new ListTag();
        slots.forEach((slotId, stacks) -> stacks.forEach((index, stack) -> {
            if (stack.isEmpty()) return;
            CompoundTag entry = new CompoundTag();
            entry.putString("slot", slotId.toString());
            entry.putInt("index", index);
            ItemStack.CODEC.encodeStart(ops, stack).ifSuccess(tag -> entry.put("stack", tag));
            if (entry.contains("stack")) list.add(entry);
        }));
        output.put("items", list);
    }

    private static void write(RegistryFriendlyByteBuf buffer, KittedInventory inventory) {
        buffer.writeVarInt(inventory.visualModeMask);
        List<Removed> entries = new ArrayList<>();
        inventory.forEach((slotId, index, stack) -> entries.add(new Removed(slotId, index, stack)));
        buffer.writeVarInt(entries.size());
        for (Removed entry : entries) {
            ResourceLocation.STREAM_CODEC.encode(buffer, entry.slotId());
            buffer.writeVarInt(entry.index());
            ItemStack.STREAM_CODEC.encode(buffer, entry.stack());
        }
    }

    private static KittedInventory read(RegistryFriendlyByteBuf buffer) {
        KittedInventory inventory = new KittedInventory();
        inventory.setVisualModeMask(buffer.readVarInt());
        for (int left = buffer.readVarInt(); left > 0; left--) {
            ResourceLocation slotId = ResourceLocation.STREAM_CODEC.decode(buffer);
            int index = buffer.readVarInt();
            inventory.set(slotId, index, ItemStack.STREAM_CODEC.decode(buffer));
        }
        return inventory;
    }

    /** An entry that cannot be read, such as an item of a removed mod, is skipped without losing the others. */
    public void load(CompoundTag input, HolderLookup.Provider registries) {
        slots.clear();
        setVisualModeMask(input.contains("visual_mode_mask", Tag.TAG_INT) ? input.getInt("visual_mode_mask") : VisualModeMask.DEFAULT);
        health = input.getFloat("health");
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ListTag list = input.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ResourceLocation slotId = ResourceLocation.tryParse(entry.getString("slot"));
            int index = entry.contains("index", Tag.TAG_INT) ? entry.getInt("index") : -1;
            if (slotId == null || index < 0 || !entry.contains("stack")) continue;
            ItemStack.CODEC.parse(ops, entry.get("stack")).result().ifPresent(stack -> set(slotId, index, stack));
        }
    }
}
