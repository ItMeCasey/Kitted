package com.itmecasey.kitted.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SlotDefinitionTest {
    @Test
    void fillsInDefaults() {
        SlotDefinition slot = new SlotDefinition("kitted:ring", 2, null, 0, null, 4, "kitted");
        assertEquals(SlotDefinition.DEFAULT_ICON, slot.icon());
        assertEquals(MergePolicy.HIGHEST, slot.mergePolicy());
    }

    @Test
    void rejectsBadValues() {
        assertThrows(IllegalArgumentException.class, () -> SlotDefinition.of("kitted:Ring", 1, "kitted"));
        assertThrows(IllegalArgumentException.class, () -> SlotDefinition.of("ring", 1, "kitted"));
        assertThrows(IllegalArgumentException.class, () -> SlotDefinition.of("kitted:ring", -1, "kitted"));
    }
}
