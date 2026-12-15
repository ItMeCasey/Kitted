package com.itmecasey.kitted.forge;

import com.itmecasey.kitted.forge.client.KittedForgeClient;
import com.itmecasey.kitted.plugin.PluginLoader;
import com.itmecasey.kitted.storage.KittedStore;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Entry point. */
@Mod(KittedForge.ID)
public final class KittedForge {
    public static final String ID = "kitted";

    public KittedForge(FMLJavaModLoadingContext context) {
        var bus = context.getModBusGroup();
        KittedStore.provider(ForgeStore::of);
        ForgeNetwork.register();
        ForgeEvents.register();
        ForgeScripting.install();
        FMLCommonSetupEvent.getBus(bus).addListener((FMLCommonSetupEvent event) -> event.enqueueWork(PluginLoader::load));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            FMLClientSetupEvent.getBus(bus).addListener((FMLClientSetupEvent event) -> event.enqueueWork(PluginLoader::loadClient));
            KittedForgeClient.install(context);
        }
        // Every server, the integrated one too, encodes with its own registries.
        ServerStartingEvent.BUS.addListener((ServerStartingEvent event) -> {
            MinecraftServer server = event.getServer();
            ForgeNetwork.serverRegistries = server::registryAccess;
        });
        if (Boolean.getBoolean("kitted.selftest") || System.getenv("KITTED_SHOTS") != null
                || System.getenv("KITTED_PLAYTEST") != null) {
            installDevTools();
        }
    }

    private static void installDevTools() {
        try {
            Class.forName("com.itmecasey.kitted.forge.dev.ForgeDev").getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("A Kitted test was asked for, but this build has no development tools (-PdevTools)", e);
        }
    }
}
