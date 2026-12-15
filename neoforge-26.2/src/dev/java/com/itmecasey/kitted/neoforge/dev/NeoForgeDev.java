package com.itmecasey.kitted.neoforge.dev;

import com.itmecasey.kitted.dev.SelfTest;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Development hooks, built only with -PdevTools. */
public final class NeoForgeDev {
    private NeoForgeDev() {
    }

    public static void install() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
            SelfTest.run(event.getServer());
            StorageSelfTest.run(event.getServer());
            TrackerSelfTest.run(event.getServer());
            MenuSelfTest.run(event.getServer());
            ScriptSelfTest.run(event.getServer());
            SelfTest.done();
            event.getServer().halt(false);
        });
    }
}
