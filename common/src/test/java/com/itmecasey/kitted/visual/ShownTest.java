package com.itmecasey.kitted.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ShownTest {
    @Test
    void armorAndHiddenIgnoreClothing() {
        for (boolean has : new boolean[] {true, false}) {
            for (boolean fallback : new boolean[] {true, false}) {
                assertEquals(Shown.ARMOR, Shown.of(VisualMode.ARMOR, has, fallback));
                assertEquals(Shown.NOTHING, Shown.of(VisualMode.HIDDEN, has, fallback));
            }
        }
    }

    @Test
    void clothingModeFallsBackByChoice() {
        assertEquals(Shown.CLOTHING, Shown.of(VisualMode.CLOTHING, true, false));
        assertEquals(Shown.ARMOR, Shown.of(VisualMode.CLOTHING, false, true));
        assertEquals(Shown.NOTHING, Shown.of(VisualMode.CLOTHING, false, false));
    }
}
