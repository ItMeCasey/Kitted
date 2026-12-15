package com.itmecasey.kitted.plugin;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import com.itmecasey.kitted.api.IAccessoryItem;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Which behavior a stack has: one registered for its item, else the item itself if it is an {@link IAccessoryItem},
 * else the first registered tag it is in.
 */
public final class BehaviorRegistry {
    private static final Map<Item, IAccessoryItem> ITEMS = new LinkedHashMap<>();
    private static final Map<TagKey<Item>, IAccessoryItem> TAGS = new LinkedHashMap<>();

    private BehaviorRegistry() {
    }

    /** The first registration wins; returns false for a later one. */
    static boolean register(Item item, IAccessoryItem behavior) {
        return ITEMS.putIfAbsent(item, behavior) == null;
    }

    static boolean register(TagKey<Item> tag, IAccessoryItem behavior) {
        return TAGS.putIfAbsent(tag, behavior) == null;
    }

    public static Optional<IAccessoryItem> get(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        IAccessoryItem registered = ITEMS.get(stack.getItem());
        if (registered != null) return Optional.of(registered);
        if (stack.getItem() instanceof IAccessoryItem own) return Optional.of(own);
        return TAGS.entrySet().stream().filter(entry -> stack.is(entry.getKey())).map(Map.Entry::getValue).findFirst();
    }
}
