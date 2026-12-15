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

    /** {@code <namespace>:slots/<name>} of the slot id, the items that may go into that slot. */
    public static TagKey<Item> slot(Identifier slotId) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(slotId.getNamespace(), "slots/" + slotId.getPath()));
    }

    public static boolean fits(ItemStack stack, Identifier slotId) {
        return stack.is(slot(slotId));
    }
}
