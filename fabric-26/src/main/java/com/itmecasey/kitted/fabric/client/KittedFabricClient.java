package com.itmecasey.kitted.fabric.client;

import com.itmecasey.kitted.client.ClientSettings;
import com.itmecasey.kitted.client.KittedLayer;
import com.itmecasey.kitted.client.KittedRenderData;
import com.itmecasey.kitted.client.popover.Popover;
import com.itmecasey.kitted.mixin.KittedStateHolder;
import com.itmecasey.kitted.net.KittedNet;
import com.itmecasey.kitted.plugin.PluginLoader;
import com.itmecasey.kitted.saved.ClientEquipment;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Client wiring: the popover on the vanilla inventory screen, the setting and the rendering. */
public final class KittedFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PluginLoader.loadClient();
        registerConfig();

        // The mixin gives the render state a place for what Kitted adds.
        KittedRenderData.access = new KittedRenderData.Access() {
            @Override
            public void set(AvatarRenderState state, KittedRenderData.Extras extras) {
                ((KittedStateHolder) state).kitted$extras(extras);
            }

            @Override
            public KittedRenderData.Extras get(AvatarRenderState state) {
                return ((KittedStateHolder) state).kitted$extras();
            }
        };
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) {
                helper.register(new KittedLayer(avatar, context.getModelSet(), context.getEquipmentRenderer()));
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientEquipment.clear());
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventory)) return;
            // Creative swaps this screen for its own while it is being set up; it gets no popover.
            if (client.player.hasInfiniteMaterials()) return;
            Popover.attach(inventory,
                    new Popover.Link(() -> ClientEquipment.of(Minecraft.getInstance().player.getUUID()),
                            KittedNet::toServer, KittedNet::toServer),
                    widget -> Screens.getWidgets(screen).add(widget));
            ScreenEvents.remove(screen).register(closing -> Popover.detach(closing));
            ScreenEvents.beforeRender(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                Popover popover = Popover.current();
                if (popover != null) popover.extractBackground(graphics);
            });
            ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                Popover popover = Popover.current();
                if (popover != null) popover.extractTooltip(graphics, mouseX, mouseY);
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                Popover popover = Popover.current();
                return popover == null || !popover.swallowsClick(event.x(), event.y());
            });
            ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
                Popover popover = Popover.current();
                return popover == null || !popover.swallowsClick(event.x(), event.y());
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mouseX, mouseY, horizontal, vertical) -> {
                Popover popover = Popover.current();
                return popover == null || !popover.wheel(mouseX, mouseY, vertical);
            });
        });
    }

    /** The one client setting, through Barely Core's config so that it looks the same on every loader. */
    private static void registerConfig() {
        var builder = BarelyCoreConfigs.builder("kitted", BarelyCoreConfigs.Side.CLIENT, "kitted-client");
        var emptyClothingShowsArmor = builder.translation("kitted.config.empty_clothing_shows_armor")
                .define("emptyClothingShowsArmor", true);
        builder.onChange(() -> ClientSettings.emptyClothingShowsArmor = emptyClothingShowsArmor.get());
        builder.register();
        ClientSettings.emptyClothingShowsArmor = emptyClothingShowsArmor.get();
    }
}
