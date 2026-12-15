package com.itmecasey.kitted.neoforge.client;

import com.itmecasey.kitted.client.ClientSettings;
import com.itmecasey.kitted.client.KittedLayer;
import com.itmecasey.kitted.client.KittedRenderData;
import com.itmecasey.kitted.client.popover.Popover;
import com.itmecasey.kitted.neoforge.KittedAttachments;
import com.itmecasey.kitted.storage.KittedInventory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;

/** Client wiring: the popover on the vanilla inventory screen, the setting and the rendering. */
public final class KittedNeoForgeClient {
    private static final ModConfigSpec.BooleanValue EMPTY_CLOTHING_SHOWS_ARMOR;
    private static final ModConfigSpec CONFIG;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        EMPTY_CLOTHING_SHOWS_ARMOR =
                builder.translation("kitted.config.empty_clothing_shows_armor").define("emptyClothingShowsArmor", true);
        CONFIG = builder.build();
    }

    private KittedNeoForgeClient() {
    }

    private static final net.minecraft.util.context.ContextKey<KittedRenderData.Extras> EXTRAS =
            new net.minecraft.util.context.ContextKey<>(Identifier.fromNamespaceAndPath("kitted", "extras"));

    public static void register(IEventBus modBus, ModContainer container) {
        KittedRenderData.access = new KittedRenderData.Access() {
            @Override
            public void set(AvatarRenderState state, KittedRenderData.Extras extras) {
                state.setRenderData(EXTRAS, extras);
            }

            @Override
            public KittedRenderData.Extras get(AvatarRenderState state) {
                return state.getRenderData(EXTRAS);
            }
        };
        container.registerConfig(ModConfig.Type.CLIENT, CONFIG);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((ModConfigEvent.Loading event) -> readConfig(event.getConfig()));
        modBus.addListener((ModConfigEvent.Reloading event) -> readConfig(event.getConfig()));
        modBus.addListener(KittedNeoForgeClient::addModifiers);
        modBus.addListener(KittedNeoForgeClient::addLayers);

        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onInit);
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Closing event) -> Popover.detach(event.getScreen()));
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onBackground);
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onRenderDone);
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onPressed);
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onDragged);
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onReleased);
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onScrolled);
    }

    private static void readConfig(ModConfig config) {
        if (config.getSpec() == CONFIG) ClientSettings.emptyClothingShowsArmor = EMPTY_CLOTHING_SHOWS_ARMOR.get();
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
                new Popover.Link(() -> Minecraft.getInstance().player.getData(KittedAttachments.INVENTORY),
                        payload -> ClientPacketDistributor.sendToServer(payload),
                        payload -> ClientPacketDistributor.sendToServer(payload)),
                event::addListener);
    }

    private static void onBackground(ScreenEvent.Render.Background event) {
        Popover popover = Popover.current();
        if (popover != null && survivalInventory(event)) popover.extractBackground(event.getGuiGraphics());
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
        if (popover.pressScroll(event.getMouseX(), event.getMouseY())
                || popover.swallowsClick(event.getMouseX(), event.getMouseY())) {
            event.setCanceled(true);
        }
    }

    private static void onDragged(ScreenEvent.MouseDragged.Pre event) {
        Popover popover = Popover.current();
        if (popover != null && survivalInventory(event) && popover.dragScroll(event.getMouseY())) event.setCanceled(true);
    }

    private static void onReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        Popover popover = Popover.current();
        if (popover == null || !survivalInventory(event)) return;
        if (popover.releaseScroll() || popover.swallowsClick(event.getMouseX(), event.getMouseY())) event.setCanceled(true);
    }

    private static void onScrolled(ScreenEvent.MouseScrolled.Pre event) {
        Popover popover = Popover.current();
        if (popover != null && survivalInventory(event)
                && popover.wheel(event.getMouseX(), event.getMouseY(), event.getScrollDeltaY())) event.setCanceled(true);
    }

    // ---- rendering ----

    private static void addModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                KittedInventory inventory = avatar instanceof Player player
                        ? player.getExistingData(KittedAttachments.INVENTORY).orElse(null) : null;
                if (inventory == null) {
                    KittedRenderData.clear(state);
                    return;
                }
                KittedRenderData.extract(inventory, avatar, state, Minecraft.getInstance().getItemModelResolver());
            }
        });
    }

    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            addLayer(event, event.getPlayerRenderer(skin));
            addLayer(event, event.getMannequinRenderer(skin));
        }
    }

    private static void addLayer(EntityRenderersEvent.AddLayers event, AvatarRenderer<?> renderer) {
        if (renderer == null) return;
        renderer.addLayer(new KittedLayer(renderer, event.getEntityModels(), event.getContext().getEquipmentRenderer()));
    }
}
