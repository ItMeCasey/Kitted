package com.itmecasey.kitted.dev;

import com.itmecasey.kitted.storage.KittedStore;
import static com.itmecasey.kitted.dev.ShotTour.check;
import static com.itmecasey.kitted.dev.ShotTour.click;
import static com.itmecasey.kitted.dev.ShotTour.create;
import static com.itmecasey.kitted.dev.ShotTour.equipped;
import static com.itmecasey.kitted.dev.ShotTour.mode;
import static com.itmecasey.kitted.dev.ShotTour.popover;
import static com.itmecasey.kitted.dev.ShotTour.screen;
import static com.itmecasey.kitted.dev.ShotTour.server;
import static com.itmecasey.kitted.dev.ShotTour.shot;
import static com.itmecasey.kitted.dev.ShotTour.then;
import static com.itmecasey.kitted.dev.ShotTour.vanillaSlot;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.itmecasey.kitted.menu.KittedSlots;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.VisualMode;
import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

/**
 * A play session, scripted: dress a new character with plain clicks and drags, show off the looks, die and come back with
 * and without keepInventory, quit and reopen the world, reload datapacks, change dimension and change game mode. Every
 * step is checked, and the screenshots are the ones a person would take. Started with KITTED_PLAYTEST set.
 */
final class PlayScript {
    private static final ResourceLocation RING = ResourceLocation.parse("kitted:ring");
    private static final ResourceLocation TRINKET = ResourceLocation.parse("kitted_dev:trinket");
    private static final String WORLD = "kitted_tour";
    private static final Vec3[] DEATH = new Vec3[1];
    /** Where the character starts, so that a teleport back never lands in the air. */
    private static final Vec3[] START = new Vec3[1];

    private PlayScript() {
    }

    static void script(Minecraft mc) {
        then(200, () -> create(mc));
        then(100, () -> server(mc, PlayScript::setUp));
        then(80, () -> com.itmecasey.kitted.compat.ClientCompat.setScreen(mc, new InventoryScreen(mc.player)));
        then(10, () -> click(mc, popover().glyphCenter()));
        then(10, () -> check("the popover opens from the glyph", popover().isOpen()));
        then(5, () -> shot(mc, "01_new_character"));

        // Plain clicks and drags: a stack of three nuggets onto a ring place, which takes one.
        then(5, () -> click(mc, vanillaSlot(mc, 9)));
        then(5, () -> check("a click picks up the stack", screen(mc).getMenu().getCarried().is(Items.GOLD_NUGGET)
                && screen(mc).getMenu().getCarried().getCount() == 3));
        then(5, () -> click(mc, popover().slotCenter(KittedSlots.CLOTHING)));
        then(10, () -> check("a ring place takes one and the rest stays on the cursor",
                equipped(mc).get(RING, 0).getCount() == 1 && screen(mc).getMenu().getCarried().getCount() == 2));
        then(5, () -> click(mc, vanillaSlot(mc, 9)));
        then(10, () -> check("the rest goes back to the inventory", screen(mc).getMenu().getCarried().isEmpty()
                && screen(mc).getMenu().slots.get(9).getItem().getCount() == 2));

        // A shirt dragged on, then off into another inventory place, then back on with shift click.
        then(5, () -> click(mc, vanillaSlot(mc, 10)));
        then(5, () -> click(mc, popover().slotCenter(BodyPart.CHEST.ordinal())));
        then(10, () -> check("a click puts the shirt on",
                equipped(mc).get(ResourceLocation.parse("kitted:clothing_chest"), 0).is(Items.LEATHER_CHESTPLATE)));
        then(5, () -> click(mc, popover().slotCenter(BodyPart.CHEST.ordinal())));
        then(5, () -> click(mc, vanillaSlot(mc, 20)));
        then(10, () -> check("dragging it off puts it in the inventory",
                equipped(mc).get(ResourceLocation.parse("kitted:clothing_chest"), 0).isEmpty()
                        && screen(mc).getMenu().slots.get(20).getItem().is(Items.LEATHER_CHESTPLATE)));
        then(5, () -> shiftClick(mc, 20));
        then(5, () -> shiftClick(mc, 11));
        then(5, () -> shiftClick(mc, 12));
        then(10, () -> check("shift click puts on the shirt, the pants and the stick",
                equipped(mc).get(ResourceLocation.parse("kitted:clothing_chest"), 0).is(Items.LEATHER_CHESTPLATE)
                        && equipped(mc).get(ResourceLocation.parse("kitted:clothing_legs"), 0).is(Items.LEATHER_LEGGINGS)
                        && equipped(mc).get(TRINKET, 0).is(Items.STICK)));
        then(40, () -> check("the stick gives four more health", mc.player.getMaxHealth() == 24));
        then(5, () -> shot(mc, "02_dressed"));

        // Looks.
        then(5, () -> click(mc, popover().eyeCenter(BodyPart.CHEST.ordinal())));
        then(5, () -> click(mc, popover().eyeCenter(BodyPart.LEGS.ordinal())));
        then(5, () -> click(mc, popover().eyeCenter(BodyPart.HEAD.ordinal())));
        then(5, () -> click(mc, popover().eyeCenter(BodyPart.HEAD.ordinal())));
        then(20, () -> check("clothing on the chest and legs, the head hidden",
                mode(mc, BodyPart.CHEST) == VisualMode.CLOTHING && mode(mc, BodyPart.LEGS) == VisualMode.CLOTHING
                        && mode(mc, BodyPart.HEAD) == VisualMode.HIDDEN));
        then(5, () -> shot(mc, "03_looks_in_the_inventory"));
        then(5, () -> mc.player.closeContainer());
        then(30, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        then(20, () -> shot(mc, "04_looks_in_the_world"));
        then(5, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));

        // Death without keepInventory.
        then(5, () -> server(mc, player -> {
            player.setHealth(player.getMaxHealth());
            DEATH[0] = player.position();
            player.kill();
            // At once: a moment later the dead player's surroundings no longer answer queries.
            List<Item> dropped = new ArrayList<>();
            net.minecraft.world.phys.AABB around = new net.minecraft.world.phys.AABB(DEATH[0], DEATH[0]).inflate(24);
            for (ItemEntity item : ((net.minecraft.server.level.ServerLevel) player.level())
                    .getEntitiesOfClass(ItemEntity.class, around)) {
                dropped.add(item.getItem().getItem());
            }
            check("what was worn is on the ground at once", dropped.contains(Items.LEATHER_CHESTPLATE)
                    && dropped.contains(Items.LEATHER_LEGGINGS) && dropped.contains(Items.GOLD_NUGGET)
                    && dropped.contains(Items.STICK));
            check("the armor dropped too", dropped.contains(Items.IRON_CHESTPLATE) && dropped.contains(Items.IRON_HELMET));
        }));
        then(60, () -> {
            check("the death screen appears", com.itmecasey.kitted.compat.ClientCompat.screen(mc) instanceof DeathScreen);
            shot(mc, "05_death_screen");
        });
        then(5, () -> mc.player.respawn());
        then(80, () -> {
            check("back in the world", mc.player != null && mc.player.isAlive() && com.itmecasey.kitted.compat.ClientCompat.screen(mc) == null);
            check("nothing is worn and the looks stay", equipped(mc).get(RING, 0).isEmpty()
                    && equipped(mc).get(TRINKET, 0).isEmpty()
                    && mode(mc, BodyPart.CHEST) == VisualMode.CLOTHING && mode(mc, BodyPart.HEAD) == VisualMode.HIDDEN);
            check("the health bonus is gone with the stick", mc.player.getMaxHealth() == 20);
        });
        then(5, () -> server(mc, player -> player.teleportTo(DEATH[0].x, DEATH[0].y, DEATH[0].z)));
        then(80, () -> check("the dropped items can be picked up",
                mc.player.getInventory().countItem(Items.LEATHER_CHESTPLATE) >= 1
                        && mc.player.getInventory().countItem(Items.STICK) >= 1));
        then(5, () -> shot(mc, "06_after_respawn"));

        // Dress again, then die with keepInventory.
        then(5, () -> server(mc, player -> {
            dress(player);
            com.itmecasey.kitted.compat.McCompat.setKeepInventory(player.level().getServer(), true);
        }));
        then(40, () -> check("dressed again, with the bonus", equipped(mc).get(TRINKET, 0).is(Items.STICK)
                && mc.player.getMaxHealth() == 24));
        then(5, () -> server(mc, player -> player.kill()));
        then(60, () -> check("the death screen appears again", com.itmecasey.kitted.compat.ClientCompat.screen(mc) instanceof DeathScreen));
        then(5, () -> mc.player.respawn());
        then(80, () -> check("with keepInventory everything is still worn", equipped(mc).get(RING, 0).is(Items.GOLD_NUGGET)
                && equipped(mc).get(TRINKET, 0).is(Items.STICK)
                && equipped(mc).get(ResourceLocation.parse("kitted:clothing_chest"), 0).is(Items.LEATHER_CHESTPLATE)
                && mc.player.getMaxHealth() == 24));

        // Save, quit to the title and come back.
        then(5, () -> server(mc, player -> player.setHealth(player.getMaxHealth())));
        then(40, () -> check("full health with the bonus before quitting", mc.player.getHealth() == 24));
        then(5, () -> {
            mc.level.disconnect();
            mc.disconnect(new TitleScreen(), false);
        });
        then(200, () -> mc.createWorldOpenFlows().openWorld(WORLD, () -> { }));
        then(300, () -> {
            check("the world opens again", mc.player != null && com.itmecasey.kitted.compat.ClientCompat.screen(mc) == null);
            check("everything worn is still worn", equipped(mc).get(RING, 0).is(Items.GOLD_NUGGET)
                    && equipped(mc).get(TRINKET, 0).is(Items.STICK)
                    && equipped(mc).get(ResourceLocation.parse("kitted:clothing_legs"), 0).is(Items.LEATHER_LEGGINGS));
            check("the looks are kept", mode(mc, BodyPart.CHEST) == VisualMode.CLOTHING
                    && mode(mc, BodyPart.HEAD) == VisualMode.HIDDEN);
            check("the bonus health is kept, not cut to the base", mc.player.getMaxHealth() == 24
                    && mc.player.getHealth() == 24);
        });
        then(5, () -> shot(mc, "07_after_reopening"));

        // A datapack reload with the popover open.
        then(5, () -> com.itmecasey.kitted.compat.ClientCompat.setScreen(mc, new InventoryScreen(mc.player)));
        then(10, () -> click(mc, popover().glyphCenter()));
        then(10, () -> server(mc, player -> player.level().getServer().getCommands()
                .performPrefixedCommand(player.level().getServer().createCommandSourceStack(), "reload")));
        then(200, () -> {
            check("the screen survives a reload", com.itmecasey.kitted.compat.ClientCompat.screen(mc) instanceof InventoryScreen && popover() != null);
            check("the equipment is still there after the reload", equipped(mc).get(RING, 0).is(Items.GOLD_NUGGET)
                    && equipped(mc).get(TRINKET, 0).is(Items.STICK));
        });
        then(5, () -> shot(mc, "08_after_reload"));
        then(5, () -> mc.player.closeContainer());

        // Another dimension and back.
        then(5, () -> command(mc, "execute in minecraft:the_nether run tp @s 0 100 0"));
        then(200, () -> {
            check("in the nether", mc.level.dimension() == Level.NETHER);
            check("the equipment came along", equipped(mc).get(RING, 0).is(Items.GOLD_NUGGET)
                    && equipped(mc).get(TRINKET, 0).is(Items.STICK) && mc.player.getMaxHealth() == 24);
        });
        then(5, () -> command(mc, "execute in minecraft:overworld run tp @s " + START[0].x + " " + START[0].y + " " + START[0].z));
        then(200, () -> check("back in the overworld with the equipment", mc.level.dimension() == Level.OVERWORLD
                && equipped(mc).get(RING, 0).is(Items.GOLD_NUGGET)));

        // Creative and back.
        then(5, () -> server(mc, player -> player.setGameMode(GameType.CREATIVE)));
        then(40, () -> com.itmecasey.kitted.compat.ClientCompat.setScreen(mc, new InventoryScreen(mc.player)));
        then(20, () -> {
            org.slf4j.LoggerFactory.getLogger("Kitted").info("PLAYTEST NOTE creative: screen={} popover={} mode={}",
                    com.itmecasey.kitted.compat.ClientCompat.screen(mc), popover(), mc.gameMode.getPlayerMode());
            check("creative has its own inventory", com.itmecasey.kitted.compat.ClientCompat.screen(mc) instanceof CreativeModeInventoryScreen
                    && popover() == null);
        });
        then(5, () -> mc.player.closeContainer());
        then(5, () -> server(mc, player -> player.setGameMode(GameType.SURVIVAL)));
        then(40, () -> com.itmecasey.kitted.compat.ClientCompat.setScreen(mc, new InventoryScreen(mc.player)));
        then(20, () -> {
            org.slf4j.LoggerFactory.getLogger("Kitted").info("PLAYTEST NOTE survival: screen={} popover={} mode={}",
                    com.itmecasey.kitted.compat.ClientCompat.screen(mc), popover(), mc.gameMode.getPlayerMode());
            check("back in survival the popover is there", popover() != null);
        });
        then(5, () -> click(mc, popover().glyphCenter()));
        then(10, () -> check("and it opens", popover().isOpen()));
        then(5, () -> shot(mc, "09_back_in_survival"));
        then(10, () -> {
            try {
                check("the vanilla slots were not touched", screen(mc).getMenu().slots.size() == 46 + KittedSlots.COUNT);
            } finally {
                org.slf4j.LoggerFactory.getLogger("Kitted").info("PLAYTEST DONE failures={}", ShotTour.failures());
                mc.stop();
            }
        });
    }

    private static void command(Minecraft mc, String command) {
        server(mc, player -> player.level().getServer().getCommands()
                .performPrefixedCommand(player.level().getServer().createCommandSourceStack().withEntity(player)
                        .withPosition(player.position()), command));
    }

    private static void shiftClick(Minecraft mc, int menuIndex) {
        click(mc, vanillaSlot(mc, menuIndex), 1);
    }

    /** The world's starting kit: tags and slots, then items in the first inventory places. */
    private static void setUp(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        Path pack = server.getWorldPath(LevelResource.DATAPACK_DIR).resolve("kitted-tour");
        try {
            Path tags = pack.resolve("data/kitted/tags/item/slots");
            Files.createDirectories(tags);
            write(tags, "clothing_chest", "minecraft:leather_chestplate");
            write(tags, "clothing_legs", "minecraft:leather_leggings");
            write(tags, "ring", "minecraft:gold_nugget");
            write(tags, "back", "minecraft:bundle");
            write(tags, "belt", "minecraft:lead");
            Path dev = pack.resolve("data/kitted_dev/tags/item/slots");
            Files.createDirectories(dev);
            write(dev, "trinket", "minecraft:stick");
            Path slots = pack.resolve("data/kitted/accessory_slots");
            Files.createDirectories(slots);
            Files.writeString(slots.resolve("ring.json"), "{\"size\":14,\"merge_policy\":\"add\"}");
            Files.writeString(pack.resolve("pack.mcmeta"),
                    com.itmecasey.kitted.compat.McCompat.packMeta("play"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.getPackRepository().reload();
        List<String> selected = new ArrayList<>(server.getPackRepository().getSelectedIds());
        if (!selected.contains("file/kitted-tour")) selected.add("file/kitted-tour");
        server.reloadResources(selected);

        START[0] = player.position();
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        player.getInventory().setItem(9, new ItemStack(Items.GOLD_NUGGET, 3));
        player.getInventory().setItem(10, new ItemStack(Items.LEATHER_CHESTPLATE));
        player.getInventory().setItem(11, new ItemStack(Items.LEATHER_LEGGINGS));
        player.getInventory().setItem(12, new ItemStack(Items.STICK));
    }

    /** Puts the starting kit on, as the player would have after the clicks above. */
    private static void dress(ServerPlayer player) {
        var inventory = KittedStore.of(player);
        inventory.set(RING, 0, new ItemStack(Items.GOLD_NUGGET));
        inventory.set(TRINKET, 0, new ItemStack(Items.STICK));
        inventory.set(ResourceLocation.parse("kitted:clothing_chest"), 0, new ItemStack(Items.LEATHER_CHESTPLATE));
        inventory.set(ResourceLocation.parse("kitted:clothing_legs"), 0, new ItemStack(Items.LEATHER_LEGGINGS));
        inventory.setVisualModeMask(VisualModeMask.with(VisualModeMask.with(0, BodyPart.CHEST, VisualMode.CLOTHING),
                BodyPart.HEAD, VisualMode.HIDDEN));
        Dev.platform.sync(player);
    }

    private static void write(Path folder, String name, String item) throws IOException {
        Files.writeString(folder.resolve(name + ".json"), "{\"values\":[\"" + item + "\"]}");
    }
}
