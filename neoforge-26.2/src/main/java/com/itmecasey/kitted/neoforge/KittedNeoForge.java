package com.itmecasey.kitted.neoforge;

import com.itmecasey.kitted.plugin.PluginLoader;
import com.itmecasey.kitted.slot.SlotReloader;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

/** Entry point. The screen and rendering are still to come. */
@Mod(KittedNeoForge.ID)
public final class KittedNeoForge {
    public static final String ID = "kitted";

    public KittedNeoForge(IEventBus modBus) {
        KittedAttachments.TYPES.register(modBus);
        StorageEvents.register();
        modBus.addListener(KittedNetwork::register);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(PluginLoader::load));
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(PluginLoader::loadClient));
        }
        NeoForge.EVENT_BUS.addListener((AddServerReloadListenersEvent event) -> event.addListener(
                Identifier.fromNamespaceAndPath(ID, "accessory_slots"), new SlotReloader()));
        if (Boolean.getBoolean("kitted.selftest")) installDevTools();
    }

    private static void installDevTools() {
        try {
            Class.forName("com.itmecasey.kitted.neoforge.dev.NeoForgeDev").getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("kitted.selftest is set but this build has no development tools (-PdevTools)", e);
        }
    }
}
