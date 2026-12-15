package com.itmecasey.kitted.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.itmecasey.kitted.api.AccessoryModifier;
import com.itmecasey.kitted.api.IAccessoryItem;
import com.itmecasey.kitted.api.SlotContext;
import com.itmecasey.kitted.plugin.BehaviorRegistry;
import com.itmecasey.kitted.script.ScriptHooks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Server side. Compares what a player wears with what it wore at the last look, and from the difference runs equip and
 * unequip events and keeps attribute modifiers in step. Not saved: a new login or respawn starts fresh, applies the
 * modifiers and runs no equip events.
 */
public final class EquipmentTracker {
    private static final Logger LOGGER = LoggerFactory.getLogger("Kitted");

    private record Position(ResourceLocation slotId, int index) implements Comparable<Position> {
        @Override
        public int compareTo(Position other) {
            int bySlot = slotId.compareTo(other.slotId);
            return bySlot != 0 ? bySlot : Integer.compare(index, other.index);
        }
    }

    private record Applied(Attribute attribute, java.util.UUID id) {
    }

    private static final class Seen {
        private ItemStack live = ItemStack.EMPTY;
        private ItemStack copy = ItemStack.EMPTY;
        private final List<Applied> modifiers = new ArrayList<>();
        private boolean stale;
    }

    private final Map<Position, Seen> seen = new TreeMap<>();
    private boolean started;
    private int scriptRevision;

    /** Recomputes every modifier at the next update, without equip events. For datapack reloads. */
    public void invalidate() {
        seen.values().forEach(entry -> entry.stale = true);
    }

    /** True if anything changed since the last update, so that clients need the new state. */
    public boolean update(Player player, KittedInventory inventory) {
        if (scriptRevision != ScriptHooks.revision()) {
            scriptRevision = ScriptHooks.revision();
            invalidate();
        }
        TreeMap<Position, ItemStack> current = new TreeMap<>();
        seen.keySet().forEach(position -> current.put(position, inventory.get(position.slotId(), position.index())));
        inventory.forEach((slotId, index, stack) -> current.put(new Position(slotId, index), stack));

        boolean changed = false;
        boolean events = started;
        started = true;
        for (Map.Entry<Position, ItemStack> entry : current.entrySet()) {
            Position position = entry.getKey();
            ItemStack stack = entry.getValue();
            Seen last = seen.computeIfAbsent(position, key -> new Seen());
            boolean same = ItemStack.matches(stack, last.copy);
            if (same && !last.stale) {
                last.live = stack;
                if (stack.isEmpty()) seen.remove(position);
                continue;
            }
            // A stack that only changed itself (damage, stored charge) is still the same equipment.
            boolean swapped = !same && !(stack == last.live && stack.getItem() == last.copy.getItem());
            ItemStack before = last.copy;
            removeModifiers(player, last);
            last.live = stack;
            last.copy = stack.copy();
            last.stale = false;
            if (stack.isEmpty()) seen.remove(position);
            else addModifiers(player, position, stack, last);
            changed = true;

            if (events && swapped) {
                SlotContext context = new SlotContext(player, position.slotId(), position.index());
                String slot = position.slotId().toString();
                if (!before.isEmpty()) {
                    BehaviorRegistry.get(before).ifPresent(behavior -> behavior.onUnequip(before, context));
                    ScriptHooks.fire("unequip", player, slot, position.index(), before);
                }
                if (!stack.isEmpty()) {
                    BehaviorRegistry.get(stack).ifPresent(behavior -> behavior.onEquip(stack, context));
                    ScriptHooks.fire("equip", player, slot, position.index(), stack);
                }
            }
        }
        return changed;
    }

    /** Runs {@link IAccessoryItem#accessoryTick} for everything worn. */
    public static void tick(Player player, KittedInventory inventory) {
        List<Runnable> ticks = new ArrayList<>();
        inventory.forEach((slotId, index, stack) -> BehaviorRegistry.get(stack).ifPresent(
                behavior -> ticks.add(() -> behavior.accessoryTick(stack, new SlotContext(player, slotId, index)))));
        if (ScriptHooks.listens("tick")) {
            inventory.forEach((slotId, index, stack) -> ticks.add(
                    () -> ScriptHooks.fire("tick", player, slotId.toString(), index, stack)));
        }
        // Run afterwards, so that a behavior may move or remove stacks.
        ticks.forEach(Runnable::run);
    }

    private static void removeModifiers(Player player, Seen entry) {
        for (Applied applied : entry.modifiers) {
            AttributeInstance instance = player.getAttribute(applied.attribute());
            if (instance != null) instance.removeModifier(applied.id());
        }
        entry.modifiers.clear();
    }

    private static void addModifiers(Player player, Position position, ItemStack stack, Seen entry) {
        List<AccessoryModifier> modifiers = new ArrayList<>(ScriptHooks.modifiers(stack));
        IAccessoryItem behavior = BehaviorRegistry.get(stack).orElse(null);
        if (behavior != null) {
            SlotContext context = new SlotContext(player, position.slotId(), position.index());
            modifiers.addAll(behavior.getAttributeModifiers(stack, context));
        }
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (AccessoryModifier modifier : modifiers) {
            ResourceLocation id = ResourceLocation.tryBuild("kitted", String.join("/", "accessory", position.slotId().getNamespace(),
                    position.slotId().getPath(), Integer.toString(position.index()), item.getNamespace(), item.getPath(),
                    modifier.name()));
            if (id == null) {
                LOGGER.warn("Item {} has a modifier with an invalid name: {}", item, modifier.name());
                continue;
            }
            AttributeInstance instance = player.getAttribute(modifier.attribute());
            if (instance == null) continue;
            // 1.20.1 names a modifier by UUID; the same id always gives the same one.
            java.util.UUID uuid = java.util.UUID.nameUUIDFromBytes(id.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            instance.removeModifier(uuid);
            instance.addTransientModifier(new AttributeModifier(uuid, id.toString(), modifier.amount(), modifier.operation()));
            entry.modifiers.add(new Applied(modifier.attribute(), uuid));
        }
    }
}
