package com.itmecasey.kitted.neoforge;

import com.itmecasey.kitted.neoforge.client.KittedNeoForgeClient;
import com.itmecasey.kitted.net.KittedNet;
import com.itmecasey.kitted.plugin.PluginLoader;
import com.itmecasey.kitted.storage.KittedStore;
import com.itmecasey.kitted.slot.SlotReloader;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

/** Entry point. */
@Mod(KittedNeoForge.ID)
public final class KittedNeoForge {
    public static final String ID = "kitted";

    public KittedNeoForge(IEventBus modBus, ModContainer container) {
        KittedAttachments.TYPES.register(modBus);
        KittedStore.provider(player -> player.getData(KittedAttachments.INVENTORY));
        StorageEvents.register();
        KittedScripting.install();
        // Equipment travels with the attachment's own sync, so only the slot list and requests are messages.
        KittedNet.register(player -> {
            if (player.connection != null) StorageEvents.sync(player);
        }, false);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(PluginLoader::load));
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(PluginLoader::loadClient));
            KittedNeoForgeClient.register(modBus, container);
        }
        NeoForge.EVENT_BUS.addListener((AddServerReloadListenersEvent event) -> event.addListener(
                Identifier.fromNamespaceAndPath(ID, "accessory_slots"), new SlotReloader()));
        if (Boolean.getBoolean("kitted.selftest") || System.getenv("KITTED_SHOTS") != null
                || System.getenv("KITTED_PLAYTEST") != null) installDevTools();
    }

    private static void installDevTools() {
        try {
            Class.forName("com.itmecasey.kitted.neoforge.dev.NeoForgeDev").getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("A Kitted test was asked for, but this build has no development tools (-PdevTools)", e);
        }
    }
}
