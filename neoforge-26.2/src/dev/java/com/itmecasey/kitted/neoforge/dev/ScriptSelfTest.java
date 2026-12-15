package com.itmecasey.kitted.neoforge.dev;

import static com.itmecasey.kitted.dev.SelfTest.check;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.itmecasey.kitted.menu.KittedMenu;
import com.itmecasey.kitted.neoforge.KittedAttachments;
import com.itmecasey.kitted.neoforge.KittedMenus;
import com.itmecasey.kitted.neoforge.KittedNetwork;
import com.itmecasey.kitted.neoforge.KittedScripting;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.script.KittedScriptApi;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.EventHooks;

/**
 * The script API on a real server. The Java part is what KubeJS calls; when ModJS is installed the same is also done from
 * a real server script.
 */
final class ScriptSelfTest {
    private static final String SCRIPT = """
            Kitted.addSlot('kitted_js:token', 2)
            Kitted.addModifier('minecraft:blaze_rod', 'minecraft:max_health', 'js_health', 6, 'add_value')
            Kitted.on('can_equip', e => { if (e.item() == 'minecraft:blaze_powder') e.cancel() })
            Kitted.on('equip', e => { if (e.item() == 'minecraft:blaze_rod') Kitted.addSlot('kitted_js:seen_equip', 1) })
            Kitted.on('tick', e => { throw new Error('broken on purpose (self test)') })
            """;

    private ScriptSelfTest() {
    }

    static void run(MinecraftServer server) {
        KittedScriptApi api = KittedScripting.API;
        ServerPlayer player = FakePlayerFactory.get(server.overworld(),
                new GameProfile(UUID.nameUUIDFromBytes("script".getBytes()), "script"));
        player.getData(KittedAttachments.INVENTORY);
        EventHooks.firePlayerTickPost(player);
        double base = player.getMaxHealth();

        List<String> seen = new ArrayList<>();
        api.addSlot("kitted_test:extra", 2);
        check("a script adds a slot", api.slots().contains("kitted_test:extra") && api.slotSize("kitted_test:extra") == 2);
        api.on("equip", event -> seen.add("equip " + event.item() + " " + event.slot()));
        api.on("unequip", event -> seen.add("unequip " + event.item()));
        api.on("visual", event -> seen.add("visual " + event.slot()));
        api.on("tick", event -> {
            throw new IllegalStateException("broken on purpose (self test)");
        });
        api.on("can_equip", event -> {
            if (event.stack().is(Items.BONE)) event.cancel();
        });
        check("an unknown event is refused", !api.on("nothing", event -> {
        }));
        api.addModifier("minecraft:bone", "minecraft:max_health", "bone", 2, "add_value");

        check("a script puts an item in a slot", api.setEquipped(player, "kitted_test:extra", 0, new ItemStack(Items.BONE))
                && api.isEquipped(player, "minecraft:bone") && api.equipped(player, "kitted_test:extra").size() == 2
                && !api.setEquipped(player, "kitted_test:extra", 2, new ItemStack(Items.BONE)));
        EventHooks.firePlayerTickPost(player);
        check("the equip event and a script modifier run, past a failing tick listener",
                seen.contains("equip minecraft:bone kitted_test:extra") && player.getMaxHealth() == base + 2);

        KittedMenu menu = new KittedMenu(KittedMenus.INVENTORY.get(), 1, player.getInventory(), SlotRegistry.all(),
                () -> player.getData(KittedAttachments.INVENTORY));
        boolean vetoed = menu.slots.stream().skip(KittedMenu.ACCESSORY_START)
                .noneMatch(slot -> slot.mayPlace(new ItemStack(Items.BONE)));
        check("can_equip can refuse", vetoed);

        KittedNetwork.toggle(player, new VisualTogglePayload(1));
        check("the visual event and reads follow the toggle", seen.contains("visual kitted:clothing_chest")
                && api.visualMode(player, "chest").equals("clothing"));
        api.setVisualMode(player, "chest", "armor");
        check("a script sets the visual mode", api.visualMode(player, "chest").equals("armor"));

        api.setEquipped(player, "kitted_test:extra", 0, ItemStack.EMPTY);
        EventHooks.firePlayerTickPost(player);
        check("the unequip event runs and the modifier goes",
                seen.contains("unequip minecraft:bone") && player.getMaxHealth() == base);

        api.clear();
        check("clearing drops the script's slot", !api.slots().contains("kitted_test:extra"));

        if (ModList.get().isLoaded("modjs")) modjs(server, player, base);
        else check("without ModJS the mod runs and no script slot appears",
                api.slots().stream().noneMatch(slot -> slot.startsWith("kitted_js:")));
    }

    private static void modjs(MinecraftServer server, ServerPlayer player, double base) {
        Path script = FMLPaths.GAMEDIR.get().resolve("modjs/server_scripts/kitted_selftest.js");
        try {
            Files.createDirectories(script.getParent());
            Files.writeString(script, SCRIPT);
            reload(server);
            check("ModJS: a server script adds a slot", SlotRegistry.all().stream().anyMatch(s -> s.id().equals("kitted_js:token")));
            KittedScripting.API.setEquipped(player, "kitted_js:token", 0, new ItemStack(Items.BLAZE_ROD));
            EventHooks.firePlayerTickPost(player);
            check("ModJS: the equip event and modifier run, past a throwing listener",
                    KittedScripting.API.slots().contains("kitted_js:seen_equip") && player.getMaxHealth() == base + 6);
            KittedMenu menu = new KittedMenu(KittedMenus.INVENTORY.get(), 1, player.getInventory(), SlotRegistry.all(),
                    () -> player.getData(KittedAttachments.INVENTORY));
            check("ModJS: can_equip can refuse", menu.slots.stream().skip(KittedMenu.ACCESSORY_START)
                    .noneMatch(slot -> slot.mayPlace(new ItemStack(Items.BLAZE_POWDER))));

            // Without the script file, a reload must leave nothing of it behind.
            Files.delete(script);
            reload(server);
            check("ModJS: a reload drops what the removed script added",
                    KittedScripting.API.slots().stream().noneMatch(slot -> slot.startsWith("kitted_js:")));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The command a pack maker uses to reload scripts. */
    private static void reload(MinecraftServer server) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "modjs reload");
    }
}
