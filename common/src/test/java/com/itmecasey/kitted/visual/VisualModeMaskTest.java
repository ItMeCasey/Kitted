package com.itmecasey.kitted.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VisualModeMaskTest {
    @Test
    void defaultShowsArmorEverywhere() {
        for (BodyPart part : BodyPart.values()) assertEquals(VisualMode.ARMOR, VisualModeMask.get(VisualModeMask.DEFAULT, part));
    }

    @Test
    void settingOnePartLeavesTheOthers() {
        for (BodyPart target : BodyPart.values()) {
            for (VisualMode mode : VisualMode.values()) {
                int mask = VisualModeMask.with(VisualModeMask.DEFAULT, target, mode);
                for (BodyPart part : BodyPart.values()) {
                    assertEquals(part == target ? mode : VisualMode.ARMOR, VisualModeMask.get(mask, part));
                }
            }
        }
    }

    @Test
    void cycleVisitsEveryModeAndReturns() {
        int mask = VisualModeMask.cycle(0, BodyPart.LEGS);
        assertEquals(VisualMode.CLOTHING, VisualModeMask.get(mask, BodyPart.LEGS));
        mask = VisualModeMask.cycle(mask, BodyPart.LEGS);
        assertEquals(VisualMode.HIDDEN, VisualModeMask.get(mask, BodyPart.LEGS));
        assertEquals(0, VisualModeMask.cycle(mask, BodyPart.LEGS));
    }

    @Test
    void globalToggleKeepsHiddenParts() {
        int mask = VisualModeMask.with(0, BodyPart.HEAD, VisualMode.HIDDEN);
        mask = VisualModeMask.toggleGlobal(mask);
        assertEquals(VisualMode.HIDDEN, VisualModeMask.get(mask, BodyPart.HEAD));
        assertEquals(VisualMode.CLOTHING, VisualModeMask.get(mask, BodyPart.FEET));
        assertEquals(VisualMode.CLOTHING, VisualModeMask.global(mask));
        mask = VisualModeMask.toggleGlobal(mask);
        assertEquals(VisualMode.ARMOR, VisualModeMask.get(mask, BodyPart.FEET));
    }

    @Test
    void sanitizeDropsUnusedBits() {
        assertEquals(0, VisualModeMask.sanitize(0xFFFFFFFF));
    }
}
