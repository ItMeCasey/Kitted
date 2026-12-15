package com.itmecasey.kitted.api;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

/** Where a stack is equipped. {@code index} counts from 0 inside a slot of size greater than 1. */
public record SlotContext(LivingEntity wearer, Identifier slotId, int index) {
}
