package com.itmecasey.kitted.api;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * Behavior of an accessory. Implement it on your item, or register it for another item or tag through
 * {@link AccessoryRegistration}. Every method is optional.
 */
public interface IAccessoryItem {
    /** Called on the server after the stack is put into a slot. Not called again on login or respawn. */
    default void onEquip(ItemStack stack, SlotContext context) {
    }

    /** Called on the server after the stack leaves a slot. */
    default void onUnequip(ItemStack stack, SlotContext context) {
    }

    /** Called on the server once per tick while equipped. */
    default void accessoryTick(ItemStack stack, SlotContext context) {
    }

    /** Must give the same result for the same stack and context. */
    default List<AccessoryModifier> getAttributeModifiers(ItemStack stack, SlotContext context) {
        return List.of();
    }

    /** An extra veto. The item must already be in the slot's tag. Called on both sides. */
    default boolean canEquip(ItemStack stack, SlotContext context) {
        return true;
    }
}
