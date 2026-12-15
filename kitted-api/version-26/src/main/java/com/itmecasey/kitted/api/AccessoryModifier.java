package com.itmecasey.kitted.api;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * An attribute bonus of an equipped accessory. It has a name, not an id: Kitted builds the modifier id from the slot,
 * the index, the item and this name, so two copies of one item never collide and a modifier can always be removed.
 *
 * @param name lowercase path segment, unique among this item's modifiers of one attribute
 */
public record AccessoryModifier(Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation operation) {
}
