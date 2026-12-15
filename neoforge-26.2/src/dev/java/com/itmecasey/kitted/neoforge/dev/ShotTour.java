package com.itmecasey.kitted.neoforge.dev;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.itmecasey.kitted.client.ClientSettings;
import com.itmecasey.kitted.client.screen.KittedScreen;
import com.itmecasey.kitted.menu.KittedMenu;
import com.itmecasey.kitted.neoforge.KittedAttachments;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.VisualMode;
import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Drives the real client through the screen and the rendering, using the game's own mouse handlers, and takes
 * screenshots. Prints {@code KITTED-SHOTS PASS/FAIL} lines and ends with {@code KITTED-SHOTS DONE failures=N}.
 */
final class ShotTour {
    private static final Logger LOG = LoggerFactory.getLogger("Kitted");
    private static final String WORLD = "kitted_tour";

    private record Step(int delay, Runnable action) {
    }

    private static final ArrayDeque<Step> STEPS = new ArrayDeque<>();
    private static int waiting;
    private static int ready;
    private static int failures;
    private static boolean started;

    private ShotTour() {
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (mc.gui.overlay() != null || mc.gui.screen() == null || ++ready < 40) return;
            started = true;
            mc.options.pauseOnLostFocus = false;
            script(mc);
        }
        // Toasts and chat cover the screen and would be in the frames.
        mc.gui.toastManager().clear();
        mc.gui.hud.getChat().clearMessages(false);
        if (waiting-- > 0 || STEPS.isEmpty()) return;
        Step step = STEPS.poll();
        try {
            step.action().run();
        } catch (RuntimeException e) {
            failures++;
            LOG.error("KITTED-SHOTS FAIL a step threw", e);
        }
        waiting = step.delay();
    }

    private static void then(int wait, Runnable action) {
        STEPS.add(new Step(wait, action));
    }

    private static void script(Minecraft mc) {
        then(200, () -> create(mc));
        then(100, () -> server(mc, player -> setUp(player)));
        then(40, () -> {
            check("in the world", mc.player != null && mc.gui.screen() == null);
            // The vanilla inventory is what the inventory key opens.
            mc.gui.setScreen(new InventoryScreen(mc.player));
        });
        then(10, () -> check("the Kitted screen opens in place of the inventory", mc.gui.screen() instanceof KittedScreen));
        then(10, () -> shot(mc, "1_equipment_armor"));

        then(10, () -> shiftClick(screen(mc), KittedMenu.MAIN_START + 1));
        then(10, () -> shiftClick(screen(mc), KittedMenu.MAIN_START + 2));
        then(20, () -> shiftClick(screen(mc), KittedMenu.MAIN_START + 3));
        then(10, () -> check("clothing reaches the client", equipped(mc).get(clothing(BodyPart.CHEST), 0).is(Items.LEATHER_CHESTPLATE)
                && equipped(mc).get(clothing(BodyPart.LEGS), 0).is(Items.LEATHER_LEGGINGS)
                && equipped(mc).get(clothing(BodyPart.HEAD), 0).is(Items.LEATHER_HELMET)));

        then(20, () -> click(screen(mc), 13, 34));
        then(10, () -> check("the chest eye switches to clothing", mode(mc, BodyPart.CHEST) == VisualMode.CLOTHING
                && mode(mc, BodyPart.HEAD) == VisualMode.ARMOR));
        then(10, () -> shot(mc, "2_chest_clothing"));
        then(20, () -> click(screen(mc), 101, 74));
        then(10, () -> check("the global button switches every part", mode(mc, BodyPart.HEAD) == VisualMode.ARMOR
                || VisualModeMask.global(equipped(mc).visualModeMask()) == VisualMode.CLOTHING));
        then(0, () -> {
            // One part was clothing, so the global state read as armor and the button switched to clothing.
            check("all four show clothing", mode(mc, BodyPart.HEAD) == VisualMode.CLOTHING
                    && mode(mc, BodyPart.FEET) == VisualMode.CLOTHING);
        });
        then(10, () -> shot(mc, "3_all_clothing"));
        then(20, () -> click(screen(mc), 13, 16));
        then(10, () -> check("the head eye moves on to hidden", mode(mc, BodyPart.HEAD) == VisualMode.HIDDEN));
        then(10, () -> shot(mc, "4_head_hidden"));

        then(10, () -> {
            KittedScreen screen = screen(mc);
            MouseButtonEvent down = event(screen, 97, 37, 0);
            screen.mouseClicked(down, false);
            screen.mouseDragged(event(screen, 117, 37, 0), 20, 0);
            screen.mouseReleased(event(screen, 117, 37, 0));
        });
        then(5, () -> check("dragging turns the preview", screen(mc).previewTurn() != 0));
        then(10, () -> shot(mc, "5_preview_turned"));

        then(10, () -> clickTab(mc, 1));
        then(10, () -> check("the accessories tab opens", screen(mc).getMenu().tab() == KittedMenu.Tab.ACCESSORIES));
        then(20, () -> shiftClick(screen(mc), KittedMenu.MAIN_START));
        then(10, () -> check("an accessory reaches the client",
                equipped(mc).get(Identifier.parse("kitted:ring"), 0).is(Items.GOLD_NUGGET)));
        then(10, () -> shot(mc, "6_accessories"));

        then(10, () -> clickTab(mc, 2));
        then(10, () -> click(screen(mc), slot(screen(mc), KittedMenu.MAIN_START + 4)));
        then(10, () -> click(screen(mc), slot(screen(mc), KittedMenu.GRID_START)));
        then(20, () -> check("the crafting tab crafts",
                screen(mc).getMenu().slots.get(KittedMenu.RESULT).getItem().is(Items.OAK_PLANKS)));
        then(10, () -> shot(mc, "7_crafting"));
        then(10, () -> click(screen(mc), 34, 43));
        then(20, () -> shot(mc, "8_recipe_book"));
        then(10, () -> click(screen(mc), 34, 43));
        then(10, () -> mc.player.closeContainer());

        then(40, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        then(20, () -> shot(mc, "9_world_clothing_head_hidden"));
        then(10, () -> server(mc, player -> {
            KittedInventory inventory = player.getData(KittedAttachments.INVENTORY);
            inventory.setVisualModeMask(VisualModeMask.DEFAULT);
            player.syncData(KittedAttachments.INVENTORY);
        }));
        then(20, () -> shot(mc, "10_world_armor"));
        then(10, () -> server(mc, player -> {
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
            KittedInventory inventory = player.getData(KittedAttachments.INVENTORY);
            inventory.setVisualModeMask(VisualModeMask.with(0, BodyPart.CHEST, VisualMode.CLOTHING));
            player.syncData(KittedAttachments.INVENTORY);
        }));
        then(20, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        then(20, () -> shot(mc, "11_world_elytra_over_shirt"));
        then(10, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));

        then(10, () -> {
            ClientSettings.replaceInventory = false;
            mc.gui.setScreen(new InventoryScreen(mc.player));
        });
        then(10, () -> {
            check("turned off, the vanilla inventory stays", mc.gui.screen() instanceof InventoryScreen);
            ClientSettings.replaceInventory = true;
            mc.player.closeContainer();
        });
        then(10, () -> server(mc, player -> player.setGameMode(GameType.CREATIVE)));
        then(30, () -> mc.gui.setScreen(new InventoryScreen(mc.player)));
        then(20, () -> check("creative keeps its own inventory", mc.gui.screen() instanceof CreativeModeInventoryScreen));
        then(10, () -> shot(mc, "12_creative_button"));
        then(10, () -> {
            CreativeModeInventoryScreen creative = (CreativeModeInventoryScreen) mc.gui.screen();
            MouseButtonEvent at = new MouseButtonEvent(creative.getGuiLeft() + creative.getXSize() + 10,
                    creative.getGuiTop() + 10, new MouseButtonInfo(0, 0));
            creative.mouseClicked(at, false);
            creative.mouseReleased(at);
        });
        then(20, () -> check("the creative button opens Kitted", mc.gui.screen() instanceof KittedScreen));
        then(10, () -> {
            LOG.info("KITTED-SHOTS DONE failures={}", failures);
            mc.stop();
        });
    }

    private static void create(Minecraft mc) {
        if (mc.getLevelSource().levelExists(WORLD)) {
            try (var access = mc.getLevelSource().createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        mc.createWorldOpenFlows().createFreshLevel(WORLD,
                new LevelSettings(WORLD, GameType.SURVIVAL,
                        new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true,
                        WorldDataConfiguration.DEFAULT),
                new WorldOptions(0L, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value()
                        .createWorldDimensions(),
                new TitleScreen());
    }

    /** Tags for the tour's items, then armor on the player and the rest in the first inventory places. */
    private static void setUp(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        Path pack = server.getWorldPath(LevelResource.DATAPACK_DIR).resolve("kitted-tour");
        try {
            Path tags = pack.resolve("data/kitted/tags/item/slots");
            Files.createDirectories(tags);
            for (Map.Entry<String, String> tag : Map.of("clothing_chest", "minecraft:leather_chestplate",
                    "clothing_legs", "minecraft:leather_leggings", "ring", "minecraft:gold_nugget",
                    "back", "minecraft:bundle", "belt", "minecraft:lead").entrySet()) {
                Files.writeString(tags.resolve(tag.getKey() + ".json"), "{\"values\":[\"" + tag.getValue() + "\"]}");
            }
            Files.writeString(pack.resolve("pack.mcmeta"),
                    "{\"pack\":{\"description\":\"tour\",\"min_format\":107,\"max_format\":107}}");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.getPackRepository().reload();
        List<String> selected = new ArrayList<>(server.getPackRepository().getSelectedIds());
        if (!selected.contains("file/kitted-tour")) selected.add("file/kitted-tour");
        server.reloadResources(selected);

        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        ItemStack[] items = {new ItemStack(Items.GOLD_NUGGET), new ItemStack(Items.LEATHER_CHESTPLATE),
                new ItemStack(Items.LEATHER_LEGGINGS), new ItemStack(Items.LEATHER_HELMET), new ItemStack(Items.OAK_LOG)};
        // The first main inventory places, above the hotbar.
        for (int i = 0; i < items.length; i++) player.getInventory().setItem(9 + i, items[i]);
    }

    private interface OnServer {
        void run(ServerPlayer player);
    }

    private static void server(Minecraft mc, OnServer action) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> action.run(server.getPlayerList().getPlayer(mc.player.getUUID())));
    }

    private static KittedScreen screen(Minecraft mc) {
        return (KittedScreen) mc.gui.screen();
    }

    private static KittedInventory equipped(Minecraft mc) {
        return mc.player.getData(KittedAttachments.INVENTORY);
    }

    private static VisualMode mode(Minecraft mc, BodyPart part) {
        return VisualModeMask.get(equipped(mc).visualModeMask(), part);
    }

    private static Identifier clothing(BodyPart part) {
        return Identifier.parse(part.clothingSlotId());
    }

    /** A click at a point of the panel. */
    private static MouseButtonEvent event(KittedScreen screen, int x, int y, int modifiers) {
        return new MouseButtonEvent(screen.getGuiLeft() + x, screen.getGuiTop() + y, new MouseButtonInfo(0, modifiers));
    }

    private static int[] slot(KittedScreen screen, int index) {
        var slot = screen.getMenu().slots.get(index);
        return new int[] {slot.x + 8, slot.y + 8};
    }

    private static void click(KittedScreen screen, int[] at) {
        click(screen, at[0], at[1]);
    }

    private static void click(KittedScreen screen, int x, int y) {
        screen.mouseClicked(event(screen, x, y, 0), false);
        screen.mouseReleased(event(screen, x, y, 0));
    }

    private static void shiftClick(KittedScreen screen, int index) {
        int[] at = slot(screen, index);
        screen.mouseClicked(event(screen, at[0], at[1], 1), false);
        screen.mouseReleased(event(screen, at[0], at[1], 1));
    }

    /** Tabs sit above the panel, each as wide as its name plus 8, two apart. */
    private static void clickTab(Minecraft mc, int which) {
        String[] names = {"kitted.tab.equipment", "kitted.tab.accessories", "kitted.tab.crafting"};
        int x = 0;
        for (int i = 0; i < which; i++) {
            x += mc.font.width(net.minecraft.network.chat.Component.translatable(names[i])) + 10;
        }
        click(screen(mc), x + 8, -7);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "kitted_" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                message -> LOG.info("KITTED-SHOTS saved {}", name));
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            LOG.info("KITTED-SHOTS PASS {}", name);
        } else {
            failures++;
            LOG.error("KITTED-SHOTS FAIL {}", name);
        }
    }
}
