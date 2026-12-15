package com.itmecasey.kitted.forge;

import com.itmecasey.kitted.forge.client.KittedForgeClient;
import com.itmecasey.kitted.net.KittedNet;
import com.itmecasey.kitted.plugin.PluginLoader;
import com.itmecasey.kitted.saved.EquipmentSync;
import com.itmecasey.kitted.saved.SavedStore;
import com.itmecasey.kitted.storage.KittedStore;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Entry point. */
@Mod(KittedForge.ID)
public final class KittedForge {
    public static final String ID = "kitted";

    public KittedForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        KittedStore.provider(SavedStore::of);
        KittedNet.register(EquipmentSync::send, true);
        ForgeEvents.register();
        ForgeScripting.install();
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(PluginLoader::load));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            bus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(PluginLoader::loadClient));
            KittedForgeClient.install(bus);
        }
        if (Boolean.getBoolean("kitted.selftest") || System.getenv("KITTED_SHOTS") != null
                || System.getenv("KITTED_PLAYTEST") != null) {
            installDevTools(bus);
        }
    }

    private static void installDevTools(IEventBus bus) {
        try {
            Class.forName("com.itmecasey.kitted.forge.dev.ForgeDev").getMethod("install", IEventBus.class).invoke(null, bus);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("A Kitted test was asked for, but this build has no development tools (-PdevTools)", e);
        }
    }
}
