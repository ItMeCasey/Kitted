package com.itmecasey.kitted.fabric.client;

import com.itmecasey.kitted.client.KittedConfig;
import com.itmecasey.kitted.client.KittedLayer;
import com.itmecasey.kitted.client.popover.Popover;
import com.itmecasey.kitted.net.KittedNet;
import com.itmecasey.kitted.plugin.PluginLoader;
import com.itmecasey.kitted.saved.ClientEquipment;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

/** Client wiring: the popover on the vanilla inventory screen, the setting and the rendering. */
public final class KittedFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PluginLoader.loadClient();
        KittedConfig.register();

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerRenderer player) helper.register(new KittedLayer(player));
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientEquipment.clear());
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventory)) return;
            // Creative swaps this screen for its own while it is being set up; it gets no popover.
            if (client.player.getAbilities().instabuild) return;
            Popover.attach(inventory,
                    new Popover.Link(() -> ClientEquipment.of(Minecraft.getInstance().player.getUUID()),
                            KittedNet::toServer, KittedNet::toServer),
                    widget -> Screens.getButtons(screen).add((net.minecraft.client.gui.components.AbstractWidget) widget));
            ScreenEvents.remove(screen).register(closing -> Popover.detach(closing));
            ScreenEvents.beforeRender(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                Popover popover = Popover.current();
                if (popover != null) popover.extractBackground(graphics);
            });
            ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                Popover popover = Popover.current();
                if (popover != null) popover.extractTooltip(graphics, mouseX, mouseY);
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s, x, y, button) -> {
                Popover popover = Popover.current();
                return popover == null || !popover.swallowsClick(x, y);
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((s, x, y, button) -> {
                Popover popover = Popover.current();
                return popover == null || !popover.swallowsClick(x, y);
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mouseX, mouseY, horizontal, vertical) -> {
                Popover popover = Popover.current();
                return popover == null || !popover.wheel(mouseX, mouseY, vertical);
            });
        });
    }
}
