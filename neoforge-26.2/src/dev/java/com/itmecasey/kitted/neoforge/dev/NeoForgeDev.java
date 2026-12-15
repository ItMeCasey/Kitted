package com.itmecasey.kitted.neoforge.dev;

import com.itmecasey.kitted.dev.SelfTest;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Development hooks, built only with -PdevTools. */
public final class NeoForgeDev {
    private NeoForgeDev() {
    }

    public static void install() {
        if (net.neoforged.fml.loading.FMLEnvironment.getDist() == net.neoforged.api.distmarker.Dist.CLIENT
                && (System.getenv("KITTED_SHOTS") != null || System.getenv("KITTED_PLAYTEST") != null)) {
            NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> ShotTour.tick());
        }
        if (!Boolean.getBoolean("kitted.selftest")) return;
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
