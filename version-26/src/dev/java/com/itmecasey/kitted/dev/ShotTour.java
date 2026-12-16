package com.itmecasey.kitted.dev;

import com.itmecasey.kitted.storage.KittedStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.itmecasey.kitted.client.popover.Popover;
import com.itmecasey.kitted.menu.KittedSlots;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.VisualMode;
import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
 * Drives the real client through the vanilla inventory screen and the popover, using NeoForge's own screen mouse hooks (the
 * ones the mouse handler calls), and takes screenshots. Prints {@code KITTED-SHOTS PASS/FAIL} lines and ends with
 * {@code KITTED-SHOTS DONE failures=N}.
 */
public final class ShotTour {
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

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (com.itmecasey.kitted.compat.ClientCompat.overlay(mc) != null || com.itmecasey.kitted.compat.ClientCompat.screen(mc) == null || ++ready < 40) return;
            started = true;
            mc.options.pauseOnLostFocus = false;
            if (System.getenv("KITTED_PLAYTEST") != null) PlayScript.script(mc);
            else script(mc);
        }
        // Toasts and chat cover the screen and would be in the frames.
        com.itmecasey.kitted.compat.ClientCompat.clearToasts(mc);
        com.itmecasey.kitted.compat.ClientCompat.clearChat(mc);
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

    static void then(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    private static void script(Minecraft mc) {
        then(200, () -> create(mc));
        then(100, () -> server(mc, ShotTour::setUp));
        then(40, () -> {
            check("in the world", mc.player != null && com.itmecasey.kitted.compat.ClientCompat.screen(mc) == null);
            com.itmecasey.kitted.compat.ClientCompat.setScreen(mc, new InventoryScreen(mc.player));
        });
        then(10, () -> {
            check("the inventory key opens the vanilla screen", com.itmecasey.kitted.compat.ClientCompat.screen(mc) != null
                    && com.itmecasey.kitted.compat.ClientCompat.screen(mc).getClass() == InventoryScreen.class);
            check("our slots are in the vanilla menu behind its 46", screen(mc).getMenu().slots.size() == 46 + KittedSlots.COUNT);
            check("the popover starts closed", !popover().isOpen());
        });
        then(10, () -> shot(mc, "1_vanilla_inventory"));

        then(10, () -> click(mc, popover().glyphCenter()));
        if (System.getenv("KITTED_VIEWER") != null) {
            Popover.areasAsked = false;
            then(40, () -> check("the recipe viewer asks for the popover's area", Popover.areasAsked));
        }
        then(1, () -> check("the popover is on the left of the inventory, with a gap", Popover.extraAreas().stream()
                .allMatch(area -> area.left() >= 0 && area.left() + area.width() <= screen(mc).leftPos - 2)
                && !Popover.extraAreas().isEmpty()));
        then(10, () -> check("the glyph opens the popover", popover().isOpen()));
        then(10, () -> shot(mc, "2_popover_open"));

        // Items are in the first main inventory places: menu slots 9 to 13.
        then(10, () -> click(mc, vanillaSlot(mc, 10), 1));
        then(10, () -> click(mc, vanillaSlot(mc, 11), 1));
        then(20, () -> click(mc, vanillaSlot(mc, 12), 1));
        then(20, () -> click(mc, vanillaSlot(mc, 9), 1));
        then(10, () -> check("shift click equips clothing and the accessory, and it reaches the client",
                equipped(mc).get(clothing(BodyPart.CHEST), 0).is(Items.LEATHER_CHESTPLATE)
                        && equipped(mc).get(clothing(BodyPart.LEGS), 0).is(Items.LEATHER_LEGGINGS)
                        && equipped(mc).get(clothing(BodyPart.HEAD), 0).is(Items.LEATHER_HELMET)
                        && equipped(mc).get(Identifier.parse("kitted:ring"), 0).is(Items.GOLD_NUGGET)));
        then(10, () -> shot(mc, "3_equipped"));

        then(10, () -> click(mc, popover().eyeCenter(BodyPart.CHEST.ordinal())));
        then(20, () -> check("the chest eye switches to clothing", mode(mc, BodyPart.CHEST) == VisualMode.CLOTHING
                && mode(mc, BodyPart.HEAD) == VisualMode.ARMOR));
        then(10, () -> shot(mc, "4_chest_clothing"));
        then(10, () -> click(mc, popover().globalCenter()));
        then(20, () -> check("the global button switches every part", mode(mc, BodyPart.HEAD) == VisualMode.CLOTHING
                && mode(mc, BodyPart.FEET) == VisualMode.CLOTHING));
        then(10, () -> shot(mc, "5_all_clothing"));
        then(10, () -> click(mc, popover().eyeCenter(BodyPart.HEAD.ordinal())));
        then(20, () -> check("the head eye moves on to hidden", mode(mc, BodyPart.HEAD) == VisualMode.HIDDEN));
        then(10, () -> shot(mc, "6_head_hidden"));

        // A click on the popover's own background must not drop what is held.
        then(10, () -> {
            screen(mc).getMenu().setCarried(new ItemStack(Items.DIRT));
            int[] spot = {popover().left() + 40, screen(mc).topPos + 100};
            click(mc, spot);
        });
        then(10, () -> {
            check("a click on the popover background keeps the held item", screen(mc).getMenu().getCarried().is(Items.DIRT));
            screen(mc).getMenu().setCarried(ItemStack.EMPTY);
        });

        // More places than the grid shows, so that it scrolls.
        then(10, () -> check("the grid scrolls", scrollable(mc)));
        then(10, () -> shot(mc, "7_accessories_scrolled"));

        // The recipe book moves the vanilla panel; the popover gets out of its way.
        then(10, () -> {
            int before = popover().left();
            click(mc, new int[] {screen(mc).leftPos + 104 + 10, screen(mc).height / 2 - 22 + 9});
            BEFORE[0] = before;
        });
        then(20, () -> check("with the recipe book open the popover moves to the other side", "emi".equals(System.getenv("KITTED_VIEWER")) || popover().left() != BEFORE[0]));
        then(10, () -> shot(mc, "8_recipe_book"));
        then(10, () -> click(mc, new int[] {screen(mc).leftPos + 104 + 10, screen(mc).height / 2 - 22 + 9}));

        then(10, () -> click(mc, popover().glyphCenter()));
        then(10, () -> check("the glyph closes it again", !popover().isOpen()));
        then(10, () -> mc.player.closeContainer());

        then(40, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        then(20, () -> shot(mc, "9_world_clothing_head_hidden"));
        then(10, () -> server(mc, player -> {
            KittedStore.of(player).setVisualModeMask(VisualModeMask.DEFAULT);
            Dev.platform.sync(player);
        }));
        then(20, () -> shot(mc, "10_world_armor"));
        then(10, () -> server(mc, player -> {
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
            KittedInventory inventory = KittedStore.of(player);
            inventory.setVisualModeMask(VisualModeMask.with(0, BodyPart.CHEST, VisualMode.CLOTHING));
            Dev.platform.sync(player);
        }));
        then(20, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        then(20, () -> shot(mc, "11_world_elytra_over_shirt"));
        then(10, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));

        then(10, () -> server(mc, player -> player.setGameMode(GameType.CREATIVE)));
        then(30, () -> com.itmecasey.kitted.compat.ClientCompat.setScreen(mc, new InventoryScreen(mc.player)));
        then(20, () -> check("creative keeps its own inventory, untouched",
                com.itmecasey.kitted.compat.ClientCompat.screen(mc) instanceof CreativeModeInventoryScreen && Popover.current() == null));
        then(10, () -> {
            LOG.info("KITTED-SHOTS DONE failures={}", failures);
            mc.stop();
        });
    }

    static int failures() {
        return failures;
    }

    private static final int[] BEFORE = new int[1];

    private static boolean scrollable(Minecraft mc) {
        Popover popover = popover();
        int[] grid = popover.slotCenter(KittedSlots.CLOTHING);
        boolean moved = popover.wheel(grid[0], grid[1], -1);
        return moved && popover.scrollRow() == 1;
    }

    static void create(Minecraft mc) {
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

    /** Tags and slots for the tour's items, then armor on the player and the rest in the first inventory places. */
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
            // Fourteen more ring places, so that the grid has more than it can show.
            Path slots = pack.resolve("data/kitted/accessory_slots");
            Files.createDirectories(slots);
            Files.writeString(slots.resolve("ring.json"), "{\"size\":14,\"merge_policy\":\"add\"}");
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
        // The main inventory places the vanilla menu numbers 9 and up.
        for (int i = 0; i < items.length; i++) player.getInventory().setItem(9 + i, items[i]);
    }

    interface OnServer {
        void run(ServerPlayer player);
    }

    static void server(Minecraft mc, OnServer action) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> action.run(server.getPlayerList().getPlayer(mc.player.getUUID())));
    }

    static AbstractContainerScreen<?> screen(Minecraft mc) {
        return (AbstractContainerScreen<?>) com.itmecasey.kitted.compat.ClientCompat.screen(mc);
    }

    static Popover popover() {
        return Popover.current();
    }

    static KittedInventory equipped(Minecraft mc) {
        return KittedStore.of(mc.player);
    }

    static VisualMode mode(Minecraft mc, BodyPart part) {
        return VisualModeMask.get(equipped(mc).visualModeMask(), part);
    }

    private static Identifier clothing(BodyPart part) {
        return Identifier.parse(part.clothingSlotId());
    }

    static int[] vanillaSlot(Minecraft mc, int menuIndex) {
        var slot = screen(mc).getMenu().slots.get(menuIndex);
        return new int[] {screen(mc).leftPos + slot.x + 8, screen(mc).topPos + slot.y + 8};
    }

    static void click(Minecraft mc, int[] at) {
        click(mc, at, 0);
    }

    /** A left click at a screen point, through the same hooks the mouse handler calls. */
    static void click(Minecraft mc, int[] at, int modifiers) {
        MouseButtonEvent event = new MouseButtonEvent(at[0], at[1], new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,
                modifiers == 0 ? 0 : com.mojang.blaze3d.platform.InputConstants.MOD_SHIFT));
        Dev.client.click(com.itmecasey.kitted.compat.ClientCompat.screen(mc), event);
    }

    static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "kitted_" + name + ".png", com.itmecasey.kitted.compat.ClientCompat.mainTarget(mc), 1,
                message -> LOG.info("{} saved {}", System.getenv("KITTED_PLAYTEST") != null ? "PLAYTEST" : "KITTED-SHOTS", name));
    }

    static void check(String name, boolean ok) {
        String tag = System.getenv("KITTED_PLAYTEST") != null ? "PLAYTEST" : "KITTED-SHOTS";
        if (ok) {
            LOG.info("{} PASS {}", tag, name);
        } else {
            failures++;
            LOG.error("{} FAIL {}", tag, name);
        }
    }
}
