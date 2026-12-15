package com.itmecasey.kitted.neoforge.client;

import com.itmecasey.kitted.client.KittedConfig;
import com.itmecasey.kitted.client.KittedLayer;
import com.itmecasey.kitted.client.popover.Popover;
import com.itmecasey.kitted.net.KittedNet;
import com.itmecasey.kitted.storage.KittedStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client wiring: the popover on the vanilla inventory screen, the setting and the rendering. */
public final class KittedNeoForgeClient {
    private KittedNeoForgeClient() {
    }

    public static void register(IEventBus modBus, ModContainer container) {
        KittedConfig.register();
        modBus.addListener(KittedNeoForgeClient::addLayers);

        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onInit);
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Closing event) -> Popover.detach(event.getScreen()));
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onBackground);
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onRenderDone);
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onPressed);
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onReleased);
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onScrolled);
    }

    // ---- the popover, on the vanilla inventory screen ----

    private static boolean survivalInventory(ScreenEvent event) {
        return event.getScreen() instanceof InventoryScreen;
    }

    private static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) return;
        // Creative swaps this screen for its own while it is being set up; it gets no popover.
        if (Minecraft.getInstance().player.hasInfiniteMaterials()) return;
        Popover.attach(screen,
                new Popover.Link(() -> KittedStore.of(Minecraft.getInstance().player), KittedNet::toServer, KittedNet::toServer),
                event::addListener);
    }

    private static void onBackground(ContainerScreenEvent.Render.Background event) {
        Popover popover = Popover.current();
        if (popover != null && event.getContainerScreen() instanceof InventoryScreen) popover.extractBackground(event.getGuiGraphics());
    }

    private static void onRenderDone(ScreenEvent.Render.Post event) {
        Popover popover = Popover.current();
        if (popover != null && survivalInventory(event)) {
            popover.extractTooltip(event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
        }
    }

    private static void onPressed(ScreenEvent.MouseButtonPressed.Pre event) {
        Popover popover = Popover.current();
        if (popover == null || !survivalInventory(event)) return;
        if (popover.swallowsClick(event.getMouseX(), event.getMouseY())) event.setCanceled(true);
    }

    private static void onReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        Popover popover = Popover.current();
        if (popover == null || !survivalInventory(event)) return;
        if (popover.swallowsClick(event.getMouseX(), event.getMouseY())) event.setCanceled(true);
    }

    private static void onScrolled(ScreenEvent.MouseScrolled.Pre event) {
        Popover popover = Popover.current();
        if (popover != null && survivalInventory(event)
                && popover.wheel(event.getMouseX(), event.getMouseY(), event.getScrollDeltaY())) event.setCanceled(true);
    }

    // ---- rendering ----

    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new KittedLayer(renderer));
        }
    }
}
