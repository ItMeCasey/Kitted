package com.itmecasey.kitted.api;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One source's definition of an accessory slot. Several sources may define the same id; Kitted merges them.
 *
 * @param id          namespaced slot id, such as {@code kitted:ring}; its item tag is {@code <namespace>:slots/<name>}
 * @param size        number of slots requested
 * @param icon        sprite id for the empty slot, {@code namespace:path}
 * @param priority    orders slots on screen and decides which source's priority and icon win
 * @param mergePolicy how {@code size} combines with other definitions
 * @param maxSize     upper limit for the merged size; 0 leaves it to other definitions
 * @param source      id of the mod or datapack namespace that made this definition; breaks priority ties
 */
public record SlotDefinition(String id, int size, String icon, int priority, MergePolicy mergePolicy, int maxSize, String source) {
    public static final String DEFAULT_ICON = "kitted:slot/generic";
    public static final int DEFAULT_MAX_SIZE = 16;

    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_]+");

    public SlotDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(source, "source");
        if (!ID.matcher(id).matches()) throw new IllegalArgumentException("Slot id must be namespace:name, such as kitted:ring: " + id);
        if (icon == null || icon.isBlank()) icon = DEFAULT_ICON;
        if (mergePolicy == null) mergePolicy = MergePolicy.HIGHEST;
        if (maxSize < 0) throw new IllegalArgumentException("max_size must not be negative for slot " + id);
        if (size < 0) throw new IllegalArgumentException("size must not be negative for slot " + id);
    }

    public static SlotDefinition of(String id, int size, String source) {
        return new SlotDefinition(id, size, DEFAULT_ICON, 0, MergePolicy.HIGHEST, 0, source);
    }
}
