package com.itmecasey.kitted.forge.dev;

import java.util.List;

import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;

/** Forge's game test server will not start without a test. The self test runs on server start, before this would. */
public final class PlaceholderTest {
    @GameTestGenerator
    public static List<TestFunction> tests() {
        return List.of(new TestFunction("kitted", "kitted.placeholder", "kitted:empty", 1, 0L, false, helper -> helper.succeed()));
    }
}
