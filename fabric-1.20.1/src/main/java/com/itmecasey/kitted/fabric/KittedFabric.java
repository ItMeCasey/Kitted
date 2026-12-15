package com.itmecasey.kitted.fabric;

import com.itmecasey.kitted.net.KittedNet;
import com.itmecasey.kitted.plugin.PluginLoader;
import com.itmecasey.kitted.saved.EquipmentSync;
import com.itmecasey.kitted.saved.SavedStore;
import com.itmecasey.kitted.storage.KittedStore;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Entry point. */
public final class KittedFabric implements ModInitializer {
    public static final String ID = "kitted";

    @Override
    public void onInitialize() {
        KittedStore.provider(SavedStore::of);
        KittedNet.register(EquipmentSync::send, true);
        FabricEvents.register();
        FabricScripting.install();
        PluginLoader.load();
        if (Boolean.getBoolean("kitted.selftest") || System.getenv("KITTED_SHOTS") != null
                || System.getenv("KITTED_PLAYTEST") != null) {
            installDevTools();
        }
    }

    private static void installDevTools() {
        try {
            Class.forName("com.itmecasey.kitted.fabric.dev.FabricDev").getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("A Kitted test was asked for, but this build has no development tools (-PdevTools)", e);
        }
    }

    static boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT;
    }
}
