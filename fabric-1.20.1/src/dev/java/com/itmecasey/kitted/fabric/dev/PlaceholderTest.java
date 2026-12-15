package com.itmecasey.kitted.fabric.dev;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** The game test server will not start without a test. The self test runs on server start, before this would. */
public final class PlaceholderTest implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void placeholder(GameTestHelper helper) {
        helper.succeed();
    }
}
