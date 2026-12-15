package com.itmecasey.kitted.api;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Item tags that decide what fits where. */
public final class KittedTags {
    private KittedTags() {
    }

    /** {@code kitted:slots/<slotId>}, the items that may go into that slot. */
    public static TagKey<Item> slot(String slotId) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("kitted", "slots/" + slotId));
    }

    public static boolean fits(ItemStack stack, String slotId) {
        return stack.is(slot(slotId));
    }
}
