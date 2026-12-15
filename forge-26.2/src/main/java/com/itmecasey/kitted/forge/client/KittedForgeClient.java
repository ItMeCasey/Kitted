package com.itmecasey.kitted.forge.client;

import com.itmecasey.kitted.client.ClientSettings;
import com.itmecasey.kitted.client.KittedLayer;
import com.itmecasey.kitted.client.KittedRenderData;
import com.itmecasey.kitted.client.popover.Popover;
import com.itmecasey.kitted.forge.ClientEquipment;
import com.itmecasey.kitted.forge.ForgeNetwork;
import com.itmecasey.kitted.forge.KittedStateHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.RegistryAccess;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Client wiring: the popover on the vanilla inventory screen, the setting and the rendering. */
public final class KittedForgeClient {
    private static final ForgeConfigSpec.BooleanValue EMPTY_CLOTHING_SHOWS_ARMOR;
    private static final ForgeConfigSpec CONFIG;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        EMPTY_CLOTHING_SHOWS_ARMOR = builder.translation("kitted.config.empty_clothing_shows_armor")
                .define("emptyClothingShowsArmor", true);
        CONFIG = builder.build();
    }

    private KittedForgeClient() {
    }

    public static void install(FMLJavaModLoadingContext context) {
        var bus = context.getModBusGroup();
        context.registerConfig(ModConfig.Type.CLIENT, CONFIG);
        ModConfigEvent.Loading.getBus(bus).addListener((ModConfigEvent.Loading event) -> readConfig(event.getConfig()));
        ModConfigEvent.Reloading.getBus(bus).addListener((ModConfigEvent.Reloading event) -> readConfig(event.getConfig()));
        EntityRenderersEvent.AddLayers.BUS.addListener(KittedForgeClient::addLayers);

        // The client's registries are its connection's.
        ForgeNetwork.clientRegistries = () -> {
            var connection = Minecraft.getInstance().getConnection();
            return connection == null ? RegistryAccess.EMPTY : connection.registryAccess();
        };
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

        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientEquipment.clear());
        ScreenEvent.Init.Post.BUS.addListener(KittedForgeClient::onInit);
        ScreenEvent.Closing.BUS.addListener((ScreenEvent.Closing event) -> Popover.detach(event.getScreen()));
        ScreenEvent.BackgroundRendered.BUS.addListener((ScreenEvent.BackgroundRendered event) -> {
            Popover popover = Popover.current();
            if (popover != null && event.getScreen() instanceof InventoryScreen) popover.extractBackground(event.getGuiGraphics());
        });
        ScreenEvent.Render.Post.BUS.addListener((ScreenEvent.Render.Post event) -> {
            Popover popover = Popover.current();
            if (popover != null && event.getScreen() instanceof InventoryScreen) {
                popover.extractTooltip(event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
            }
        });
        ScreenEvent.MouseButtonPressed.Pre.BUS.addListener((ScreenEvent.MouseButtonPressed.Pre event) -> {
            Popover popover = Popover.current();
            return popover != null && event.getScreen() instanceof InventoryScreen
                    && popover.swallowsClick(event.getMouseX(), event.getMouseY());
        });
        ScreenEvent.MouseButtonReleased.Pre.BUS.addListener((ScreenEvent.MouseButtonReleased.Pre event) -> {
            Popover popover = Popover.current();
            return popover != null && event.getScreen() instanceof InventoryScreen
                    && popover.swallowsClick(event.getMouseX(), event.getMouseY());
        });
        ScreenEvent.MouseScrolled.Pre.BUS.addListener((ScreenEvent.MouseScrolled.Pre event) -> {
            Popover popover = Popover.current();
            return popover != null && event.getScreen() instanceof InventoryScreen
                    && popover.wheel(event.getMouseX(), event.getMouseY(), event.getDeltaY());
        });
    }

    private static void readConfig(ModConfig config) {
        if (config.getSpec() == CONFIG) ClientSettings.emptyClothingShowsArmor = EMPTY_CLOTHING_SHOWS_ARMOR.get();
    }

    private static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) return;
        // Creative swaps this screen for its own while it is being set up; it gets no popover.
        if (Minecraft.getInstance().player.hasInfiniteMaterials()) return;
        Popover.attach(screen,
                new Popover.Link(() -> ClientEquipment.of(Minecraft.getInstance().player.getUUID()),
                        ForgeNetwork::toServer, ForgeNetwork::toServer),
                event::addListener);
    }

    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var type : event.getModelTypes()) {
            EntityRenderer<?, ?> player = event.getPlayerRenderer(type);
            EntityRenderer<?, ?> mannequin = event.getMannequinRenderer(type);
            addLayer(event, player instanceof AvatarRenderer<?> avatar ? avatar : null);
            addLayer(event, mannequin instanceof AvatarRenderer<?> avatar ? avatar : null);
        }
    }

    private static void addLayer(EntityRenderersEvent.AddLayers event, AvatarRenderer<?> renderer) {
        if (renderer == null) return;
        renderer.addLayer(new KittedLayer(renderer, event.getEntityModels(), event.getContext().getEquipmentRenderer()));
    }
}
