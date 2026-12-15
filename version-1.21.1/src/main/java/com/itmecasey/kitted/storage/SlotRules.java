package com.itmecasey.kitted.storage;

import java.util.Arrays;
import java.util.List;

import com.itmecasey.kitted.api.KittedTags;
import com.itmecasey.kitted.menu.EquippedContainer;
import com.itmecasey.kitted.menu.KittedSlots;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.visual.BodyPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** What may stay where, and what happens to it. */
public final class SlotRules {
    private SlotRules() {
    }

    /** Number of places in a slot: 1 for clothing, the merged size for accessories, 0 for an unknown id. */
    public static int size(ResourceLocation slotId, boolean clientSide) {
        String id = slotId.toString();
        if (Arrays.stream(BodyPart.values()).anyMatch(part -> part.clothingSlotId().equals(id))) return 1;
        return SlotRegistry.all(clientSide).stream().filter(slot -> slot.id().equals(id)).mapToInt(slot -> slot.size()).findFirst()
                .orElse(0);
    }

    /**
     * Takes out what no longer has a place (its slot is gone, smaller, left out of the popover, or its item left the slot's tag), for the
     * caller to give back to the player. Call only when tags are loaded.
     */
    public static List<ItemStack> reclaim(KittedInventory inventory) {
        var places = new java.util.HashSet<>(KittedSlots.compute(false));
        return inventory.removeIf((slotId, entry) -> !places.contains(new EquippedContainer.Place(slotId, entry.index()))
                        || !KittedTags.fits(entry.stack(), slotId))
                .stream().map(KittedInventory.Removed::stack).toList();
    }

    /** Takes everything out for a death without keepInventory. Curse of Vanishing destroys instead of dropping. */
    public static List<ItemStack> takeDeathDrops(KittedInventory inventory) {
        return inventory.removeIf((slotId, entry) -> true).stream()
                .map(KittedInventory.Removed::stack)
                .filter(stack -> !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP))
                .toList();
    }
}
