package com.itmecasey.kitted.neoforge.dev;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The game test server will not start without a test. The self test runs on server start, before this would. */
@GameTestHolder("kitted")
@PrefixGameTestTemplate(false)
public final class PlaceholderTest {
    @GameTest(template = "kitted:empty")
    public static void placeholder(GameTestHelper helper) {
        helper.succeed();
    }
}
