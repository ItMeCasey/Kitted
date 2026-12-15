package com.itmecasey.kitted.neoforge.client;

import java.util.List;

import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.kitted.client.ClientSettings;
import com.itmecasey.kitted.client.KittedLayer;
import com.itmecasey.kitted.client.KittedRenderData;
import com.itmecasey.kitted.client.screen.KittedScreen;
import com.itmecasey.kitted.menu.KittedMenu;
import com.itmecasey.kitted.neoforge.KittedAttachments;
import com.itmecasey.kitted.neoforge.KittedMenus;
import com.itmecasey.kitted.net.OpenPayload;
import com.itmecasey.kitted.storage.KittedInventory;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;

/** Client wiring: the screen, what opens it, the settings and rendering. */
public final class KittedNeoForgeClient {
    private static final ModConfigSpec.BooleanValue REPLACE_INVENTORY;
    private static final ModConfigSpec.BooleanValue EMPTY_CLOTHING_SHOWS_ARMOR;
    private static final ModConfigSpec CONFIG;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        REPLACE_INVENTORY = builder.translation("kitted.config.replace_inventory").define("replaceInventory", true);
        EMPTY_CLOTHING_SHOWS_ARMOR =
                builder.translation("kitted.config.empty_clothing_shows_armor").define("emptyClothingShowsArmor", true);
        CONFIG = builder.build();
    }

    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath("kitted", "general"));
    /** Unbound: the inventory key already opens the screen unless that is turned off. */
    public static final KeyMapping OPEN =
            new KeyMapping("key.kitted.open", InputConstants.UNKNOWN.getValue(), CATEGORY);

    private KittedNeoForgeClient() {
    }

    public static void register(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, CONFIG);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((ModConfigEvent.Loading event) -> readConfig(event.getConfig()));
        modBus.addListener((ModConfigEvent.Reloading event) -> readConfig(event.getConfig()));
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.registerCategory(CATEGORY);
            event.register(OPEN);
        });
        modBus.addListener(KittedNeoForgeClient::addScreens);
        modBus.addListener(KittedNeoForgeClient::addModifiers);
        modBus.addListener(KittedNeoForgeClient::addLayers);
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onOpening);
        NeoForge.EVENT_BUS.addListener(KittedNeoForgeClient::onInit);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft minecraft = Minecraft.getInstance();
            while (OPEN.consumeClick()) {
                if (minecraft.player != null && minecraft.gui.screen() == null) requestOpen();
            }
        });
    }

    private static void addScreens(RegisterMenuScreensEvent event) {
        event.<KittedMenu, KittedScreen>register(KittedMenus.INVENTORY.get(), KittedNeoForgeClient::screen);
    }

    private static KittedScreen screen(KittedMenu menu, Inventory inventory, Component title) {
        KittedScreen.Supplies supplies = new KittedScreen.Supplies(
                () -> inventory.player.getData(KittedAttachments.INVENTORY),
                payload -> ClientPacketDistributor.sendToServer(payload));
        return new KittedScreen(menu, inventory, title, supplies);
    }

    private static void readConfig(ModConfig config) {
        if (config.getSpec() != CONFIG) return;
        ClientSettings.replaceInventory = REPLACE_INVENTORY.get();
        ClientSettings.emptyClothingShowsArmor = EMPTY_CLOTHING_SHOWS_ARMOR.get();
    }

    private static void requestOpen() {
        ClientPacketDistributor.sendToServer(new OpenPayload());
    }

    /** The survival inventory is replaced. Creative and spectator keep their own screens. */
    private static void onOpening(ScreenEvent.Opening event) {
        Player player = Minecraft.getInstance().player;
        if (!ClientSettings.replaceInventory || player == null || player.isCreative() || player.isSpectator()) return;
        if (event.getNewScreen() == null || event.getNewScreen().getClass() != InventoryScreen.class) return;
        event.setCanceled(true);
        requestOpen();
    }

    /** Creative keeps its inventory, so it gets a button to reach clothing and accessories. Left: viewers fill the right. */
    private static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof CreativeModeInventoryScreen screen)) return;
        event.addListener(GlyphButton.plain(screen.getGuiLeft() - 18, screen.getGuiTop() + 2, 16,
                Glyph.ITEMS, () -> false, KittedNeoForgeClient::requestOpen, Component.translatable("kitted.open")));
    }

    private static void addModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                KittedInventory inventory = avatar instanceof Player player
                        ? player.getExistingData(KittedAttachments.INVENTORY).orElse(null) : null;
                if (inventory == null) {
                    state.setRenderData(KittedRenderData.ACCESSORIES, List.of());
                    state.setRenderData(KittedRenderData.WINGS, null);
                    return;
                }
                state.setRenderData(KittedRenderData.ACCESSORIES, KittedRenderData.accessories(inventory));
                state.setRenderData(KittedRenderData.WINGS, KittedRenderData.applyVisualMode(inventory, avatar, state,
                        Minecraft.getInstance().getItemModelResolver()));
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
