package com.itmecasey.kitted.api.client;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.world.item.Item;

/** Renderers by item. Client only. Registering an item again replaces its renderer. */
public final class AccessoryRendererRegistry {
    private static final Map<Item, IAccessoryRenderer> RENDERERS = new ConcurrentHashMap<>();

    private AccessoryRendererRegistry() {
    }

    public static void register(Item item, IAccessoryRenderer renderer) {
        RENDERERS.put(Objects.requireNonNull(item, "item"), Objects.requireNonNull(renderer, "renderer"));
    }

    public static Optional<IAccessoryRenderer> get(Item item) {
        return Optional.ofNullable(RENDERERS.get(item));
    }
}
