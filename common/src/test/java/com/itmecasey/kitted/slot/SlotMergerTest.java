package com.itmecasey.kitted.slot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.itmecasey.kitted.api.MergePolicy;
import com.itmecasey.kitted.api.SlotDefinition;
import org.junit.jupiter.api.Test;

class SlotMergerTest {
    private static SlotDefinition def(int size, String icon, int priority, MergePolicy policy, int max, String source) {
        return new SlotDefinition("kitted:ring", size, icon, priority, policy, max, source);
    }

    private static SlotType merged(SlotDefinition... definitions) {
        return SlotMerger.merge(List.of(definitions)).get(0);
    }

    @Test
    void takesHighestSizeThenAddsAdditiveOnes() {
        SlotType slot = merged(
                def(2, null, 0, MergePolicy.HIGHEST, 0, "a"),
                def(3, null, 0, MergePolicy.HIGHEST, 0, "b"),
                def(1, null, 0, MergePolicy.ADD, 0, "c"),
                def(1, null, 0, MergePolicy.ADD, 0, "d"));
        assertEquals(5, slot.size());
    }

    @Test
    void highestPrioritySetsMaxSizeAndIcon() {
        SlotType slot = merged(
                def(9, "a:low", 1, MergePolicy.HIGHEST, 16, "a"),
                def(1, "b:high", 5, MergePolicy.HIGHEST, 4, "b"));
        assertEquals(new SlotType("kitted:ring", 4, "b:high", 5), slot);
    }

    @Test
    void unsetFieldsFallThroughToTheNextSource() {
        SlotType slot = merged(
                def(20, null, 5, MergePolicy.HIGHEST, 0, "b"),
                def(1, "a:icon", 1, MergePolicy.HIGHEST, 3, "a"));
        assertEquals("a:icon", slot.icon());
        assertEquals(3, slot.size());
    }

    @Test
    void tiesGoToTheAlphabeticallyFirstSourceInAnyOrder() {
        List<SlotDefinition> definitions = new ArrayList<>(List.of(
                def(1, "z:icon", 2, MergePolicy.HIGHEST, 2, "zeta"),
                def(5, "a:icon", 2, MergePolicy.HIGHEST, 8, "alpha")));
        List<SlotType> forward = SlotMerger.merge(definitions);
        Collections.reverse(definitions);
        assertEquals(forward, SlotMerger.merge(definitions));
        assertEquals(new SlotType("kitted:ring", 5, "a:icon", 2), forward.get(0));
    }

    @Test
    void namespacesStaySeparateAndSortByPriority() {
        List<SlotType> slots = SlotMerger.merge(List.of(
                SlotDefinition.of("mymod:ring", 1, "mymod"),
                new SlotDefinition("kitted:ring", 2, null, 70, null, 0, "kitted")));
        assertEquals(List.of("kitted:ring", "mymod:ring"), slots.stream().map(SlotType::id).toList());
    }
}
