package com.itmecasey.kitted.script;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import com.itmecasey.kitted.api.AccessoryModifier;
import com.itmecasey.kitted.api.SlotDefinition;
import com.itmecasey.kitted.slot.SlotRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What scripts have registered. Each entry remembers its owner (a ModJS script type, or KubeJS), so that a script reload
 * can drop only its own. A script error is logged and never reaches the game.
 */
public final class ScriptHooks {
    public static final Set<String> EVENTS = Set.of("equip", "unequip", "tick", "can_equip", "visual");

    private static final Logger LOGGER = LoggerFactory.getLogger("Kitted");

    private record Listener(String owner, String event, Consumer<ScriptEvent> callback) {
    }

    private record Modifier(String owner, Item item, AccessoryModifier modifier) {
    }

    private record Slot(String owner, SlotDefinition definition) {
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static final List<Modifier> MODIFIERS = new CopyOnWriteArrayList<>();
    private static final List<Slot> SLOTS = new CopyOnWriteArrayList<>();
    /** Bumped when modifiers change, so that players' modifiers are worked out again. */
    private static volatile int revision;

    private ScriptHooks() {
    }

    static boolean on(String owner, String event, Consumer<ScriptEvent> callback) {
        String name = event.toLowerCase(Locale.ROOT);
        if (!EVENTS.contains(name) || callback == null) {
            LOGGER.warn("Kitted has no script event '{}'; there are {}", event, EVENTS);
            return false;
        }
        LISTENERS.add(new Listener(owner, name, callback));
        return true;
    }

    static void addModifier(String owner, Item item, AccessoryModifier modifier) {
        MODIFIERS.add(new Modifier(owner, item, modifier));
        revision++;
    }

    static void addSlot(String owner, SlotDefinition definition) {
        SLOTS.add(new Slot(owner, definition));
        publishSlots();
    }

    public static void clear(String owner) {
        LISTENERS.removeIf(listener -> listener.owner().equals(owner));
        if (MODIFIERS.removeIf(modifier -> modifier.owner().equals(owner))) revision++;
        if (SLOTS.removeIf(slot -> slot.owner().equals(owner))) publishSlots();
    }

    private static void publishSlots() {
        SlotRegistry.setScriptDefinitions(SLOTS.stream().map(Slot::definition).toList());
    }

    public static int revision() {
        return revision;
    }

    public static boolean listens(String event) {
        for (Listener listener : LISTENERS) if (listener.event().equals(event)) return true;
        return false;
    }

    /** Runs the listeners of an event; returns false if one of them cancelled it. */
    public static boolean fire(String event, LivingEntity player, String slot, int index, ItemStack stack) {
        if (!listens(event)) return true;
        ScriptEvent data = new ScriptEvent(player, slot, index, stack);
        for (Listener listener : LISTENERS) {
            if (!listener.event().equals(event)) continue;
            try {
                listener.callback().accept(data);
            } catch (RuntimeException | LinkageError e) {
                LOGGER.error("A {} script for Kitted's '{}' event failed", listener.owner(), event, e);
            }
        }
        return !data.isCancelled();
    }

    /** The script modifiers of an item. */
    public static List<AccessoryModifier> modifiers(ItemStack stack) {
        List<AccessoryModifier> found = new ArrayList<>();
        for (Modifier modifier : MODIFIERS) if (stack.is(modifier.item())) found.add(modifier.modifier());
        return found;
    }

    static String idOf(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
