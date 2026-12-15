package com.itmecasey.kitted.slot;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.itmecasey.kitted.api.MergePolicy;
import com.itmecasey.kitted.api.SlotDefinition;

/**
 * Merges definitions of the same slot id. The result does not depend on the order they arrive in.
 *
 * <p>The winner is the definition with the highest priority, ties broken by source id alphabetically. It gives the
 * priority; the first definition in that order that names an icon or a max size gives those. The size is the highest
 * size asked for, plus every additive size, limited to the max size.
 */
public final class SlotMerger {
    private static final Comparator<SlotDefinition> WINNER_FIRST = Comparator
            .comparingInt(SlotDefinition::priority).reversed()
            .thenComparing(SlotDefinition::source)
            // Only reached when one source defines a slot twice at one priority.
            .thenComparing(SlotDefinition::mergePolicy)
            .thenComparingInt(SlotDefinition::size)
            .thenComparing(SlotDefinition::icon)
            .thenComparingInt(SlotDefinition::maxSize);

    private SlotMerger() {
    }

    /** Merged slots, highest priority first, then by id. */
    public static List<SlotType> merge(Collection<SlotDefinition> definitions) {
        Map<String, List<SlotDefinition>> byId = new TreeMap<>();
        for (SlotDefinition definition : definitions) {
            byId.computeIfAbsent(definition.id(), id -> new ArrayList<>()).add(definition);
        }
        List<SlotType> slots = new ArrayList<>();
        byId.forEach((id, list) -> slots.add(mergeOne(id, list)));
        slots.sort(Comparator.comparingInt(SlotType::priority).reversed().thenComparing(SlotType::id));
        return List.copyOf(slots);
    }

    private static SlotType mergeOne(String id, List<SlotDefinition> definitions) {
        definitions.sort(WINNER_FIRST);
        long highest = 0;
        long added = 0;
        String icon = SlotDefinition.DEFAULT_ICON;
        int maxSize = 0;
        for (SlotDefinition definition : definitions) {
            if (definition.mergePolicy() == MergePolicy.ADD) added += definition.size();
            else highest = Math.max(highest, definition.size());
            if (icon.equals(SlotDefinition.DEFAULT_ICON)) icon = definition.icon();
            if (maxSize == 0) maxSize = definition.maxSize();
        }
        if (maxSize == 0) maxSize = SlotDefinition.DEFAULT_MAX_SIZE;
        int size = (int) Math.min(highest + added, maxSize);
        return new SlotType(id, size, icon, definitions.get(0).priority());
    }
}
