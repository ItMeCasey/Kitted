package com.itmecasey.kitted.forge.client;

import com.itmecasey.kitted.client.KittedConfig;
import com.itmecasey.kitted.client.KittedLayer;
import com.itmecasey.kitted.client.popover.Popover;
import com.itmecasey.kitted.net.KittedNet;
import com.itmecasey.kitted.saved.ClientEquipment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

/** Client wiring: the popover on the vanilla inventory screen, the setting and the rendering. */
public final class KittedForgeClient {
    private KittedForgeClient() {
    }

    public static void install(IEventBus modBus) {
        KittedConfig.register();
        modBus.addListener(KittedForgeClient::addLayers);

        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientEquipment.clear());
        bus.addListener(KittedForgeClient::onInit);
        bus.addListener((ScreenEvent.Closing event) -> Popover.detach(event.getScreen()));
        bus.addListener((ContainerScreenEvent.Render.Background event) -> {
            Popover popover = Popover.current();
            if (popover != null && event.getContainerScreen() instanceof InventoryScreen) popover.extractBackground(event.getGuiGraphics());
        });
        bus.addListener((ScreenEvent.Render.Post event) -> {
            Popover popover = Popover.current();
            if (popover != null && event.getScreen() instanceof InventoryScreen) {
                popover.extractTooltip(event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
            }
        });
        bus.addListener((ScreenEvent.MouseButtonPressed.Pre event) -> {
            Popover popover = Popover.current();
            if (popover != null && event.getScreen() instanceof InventoryScreen
                    && popover.swallowsClick(event.getMouseX(), event.getMouseY())) event.setCanceled(true);
        });
        bus.addListener((ScreenEvent.MouseButtonReleased.Pre event) -> {
            Popover popover = Popover.current();
            if (popover != null && event.getScreen() instanceof InventoryScreen
                    && popover.swallowsClick(event.getMouseX(), event.getMouseY())) event.setCanceled(true);
        });
        bus.addListener((ScreenEvent.MouseScrolled.Pre event) -> {
            Popover popover = Popover.current();
            if (popover != null && event.getScreen() instanceof InventoryScreen
                    && popover.wheel(event.getMouseX(), event.getMouseY(), event.getDeltaY())) event.setCanceled(true);
        });
    }

    private static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) return;
        // Creative swaps this screen for its own while it is being set up; it gets no popover.
        if (Minecraft.getInstance().player.hasInfiniteMaterials()) return;
        Popover.attach(screen,
                new Popover.Link(() -> ClientEquipment.of(Minecraft.getInstance().player.getUUID()),
                        KittedNet::toServer, KittedNet::toServer),
                event::addListener);
    }

    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getPlayerSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new KittedLayer(renderer));
        }
    }
}
