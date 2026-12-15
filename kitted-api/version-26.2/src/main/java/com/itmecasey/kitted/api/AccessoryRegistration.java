package com.itmecasey.kitted.api;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** What a plugin may register. */
public interface AccessoryRegistration {
    /** Adds a slot definition; it merges with datapack definitions of the same id. */
    void addSlot(SlotDefinition definition);

    /** Gives behavior to an item you do not own, including vanilla ones. */
    void registerBehavior(Item item, IAccessoryItem behavior);

    /** Gives behavior to every item in a tag. A behavior registered for the item, or the item's own, wins. */
    void registerBehavior(TagKey<Item> tag, IAccessoryItem behavior);
}
