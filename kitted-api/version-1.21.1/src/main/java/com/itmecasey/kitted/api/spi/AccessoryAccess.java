package com.itmecasey.kitted.api.spi;

import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Implemented by Kitted itself, not by other mods. It backs {@code AccessoryHelper}. */
public interface AccessoryAccess {
    List<ItemStack> equipped(LivingEntity wearer, ResourceLocation slotId);
}
