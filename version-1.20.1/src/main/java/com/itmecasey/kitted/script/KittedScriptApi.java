package com.itmecasey.kitted.script;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

import com.itmecasey.kitted.api.AccessoryHelper;
import com.itmecasey.kitted.api.AccessoryModifier;
import com.itmecasey.kitted.api.MergePolicy;
import com.itmecasey.kitted.api.SlotDefinition;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.slot.SlotType;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.storage.SlotRules;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.VisualMode;
import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The script global {@code Kitted}. Ids are strings such as {@code "kitted:ring"}. */
public final class KittedScriptApi {
    /** The loader's access to a server player's equipment. */
    public interface Platform {
        KittedInventory inventory(ServerPlayer player);

        /** Sends a changed inventory to clients. */
        void sync(ServerPlayer player);
    }

    private final String owner;
    private final Platform platform;

    public KittedScriptApi(String owner, Platform platform) {
        this.owner = owner;
        this.platform = platform;
    }

    /** Events: equip, unequip, tick, can_equip, visual. */
    public boolean on(String event, Consumer<ScriptEvent> callback) {
        return ScriptHooks.on(owner, event, callback);
    }

    /** Drops everything this script environment registered. */
    public void clear() {
        ScriptHooks.clear(owner);
    }

    /** Adds {@code size} places to a slot, creating it if it is new. */
    public void addSlot(String id, int size) {
        addSlot(id, size, 0);
    }

    public void addSlot(String id, int size, int priority) {
        ScriptHooks.addSlot(owner,
                new SlotDefinition(id, size, null, priority, MergePolicy.ADD, 0, "script_" + owner));
    }

    /**
     * Gives an attribute bonus to whoever wears the item in any Kitted slot. Operations: add_value,
     * add_multiplied_base, add_multiplied_total.
     */
    public void addModifier(String item, String attribute, String name, double amount, String operation) {
        Item found = item(item);
        Attribute holder = BuiltInRegistries.ATTRIBUTE.getOptional(new ResourceLocation(attribute))
                .orElseThrow(() -> new IllegalArgumentException("Unknown attribute " + attribute));
        AttributeModifier.Operation how = switch (operation.toLowerCase(Locale.ROOT)) {
            case "add_value" -> AttributeModifier.Operation.ADDITION;
            case "add_multiplied_base" -> AttributeModifier.Operation.MULTIPLY_BASE;
            case "add_multiplied_total" -> AttributeModifier.Operation.MULTIPLY_TOTAL;
            default -> throw new IllegalArgumentException("Unknown operation " + operation);
        };
        ScriptHooks.addModifier(owner, found, new AccessoryModifier(holder, name, amount, how));
    }

    /** Ids of all accessory slots. */
    public List<String> slots() {
        return SlotRegistry.all().stream().map(SlotType::id).toList();
    }

    public int slotSize(String slot) {
        return SlotRules.size(new ResourceLocation(slot), false);
    }

    /** One stack per place, empty ones included. */
    public List<ItemStack> equipped(ServerPlayer player, String slot) {
        return AccessoryHelper.getEquipped(player, new ResourceLocation(slot));
    }

    public boolean isEquipped(ServerPlayer player, String item) {
        Item found = item(item);
        boolean[] worn = {false};
        platform.inventory(player).forEach((slotId, index, stack) -> worn[0] |= stack.is(found));
        return worn[0];
    }

    /** Puts a stack in a place, or empties it with an empty stack. Returns false if there is no such place. */
    public boolean setEquipped(ServerPlayer player, String slot, int index, ItemStack stack) {
        ResourceLocation id = new ResourceLocation(slot);
        if (index < 0 || index >= SlotRules.size(id, false)) return false;
        platform.inventory(player).set(id, index, stack.copyWithCount(Math.min(stack.getCount(), 1)));
        platform.sync(player);
        return true;
    }

    /** armor, clothing or hidden, for head, chest, legs or feet. */
    public String visualMode(ServerPlayer player, String part) {
        return VisualModeMask.get(platform.inventory(player).visualModeMask(), part(part)).name().toLowerCase(Locale.ROOT);
    }

    public void setVisualMode(ServerPlayer player, String part, String mode) {
        KittedInventory inventory = platform.inventory(player);
        inventory.setVisualModeMask(VisualModeMask.with(inventory.visualModeMask(), part(part),
                VisualMode.valueOf(mode.toUpperCase(Locale.ROOT))));
        platform.sync(player);
    }

    private static BodyPart part(String name) {
        return BodyPart.valueOf(name.toUpperCase(Locale.ROOT));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(new ResourceLocation(id))
                .orElseThrow(() -> new IllegalArgumentException("Unknown item " + id));
    }

    /** Builds the global for one script environment, dropping what that environment registered before a reload. */
    public static Function<String, KittedScriptApi> factory(Platform platform) {
        return owner -> {
            ScriptHooks.clear(owner);
            return new KittedScriptApi(owner, platform);
        };
    }
}
