package com.itmecasey.kitted.api;

import java.util.List;
import java.util.ServiceLoader;
import java.util.function.Predicate;

import com.itmecasey.kitted.api.spi.AccessoryAccess;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Reads what is equipped. Works on both sides. */
public final class AccessoryHelper {
    private static final AccessoryAccess ACCESS = ServiceLoader
            .load(AccessoryAccess.class, AccessoryHelper.class.getClassLoader())
            .findFirst()
            .orElse((wearer, slotId) -> List.of());

    private AccessoryHelper() {
    }

    /**
     * The stacks in a slot, one entry per index, empty stacks included. The list cannot be changed; the stacks are the
     * live ones, so damaging an item works. An unknown slot id gives an empty list.
     */
    public static List<ItemStack> getEquipped(LivingEntity wearer, ResourceLocation slotId) {
        return ACCESS.equipped(wearer, slotId);
    }

    public static boolean isEquipped(LivingEntity wearer, ResourceLocation slotId, Predicate<ItemStack> test) {
        return getEquipped(wearer, slotId).stream().anyMatch(stack -> !stack.isEmpty() && test.test(stack));
    }
}
