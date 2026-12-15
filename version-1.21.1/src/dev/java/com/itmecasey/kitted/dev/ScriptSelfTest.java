package com.itmecasey.kitted.dev;

import com.itmecasey.kitted.storage.KittedStore;
import static com.itmecasey.kitted.dev.SelfTest.check;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.itmecasey.kitted.menu.KittedSlots;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.script.KittedScriptApi;
import com.itmecasey.kitted.slot.SlotRegistry;
import net.minecraft.world.inventory.Slot;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The script API on a real server. The Java part is what KubeJS calls; when ModJS is installed the same is also done from
 * a real server script.
 */
final class ScriptSelfTest {
    private static final String SCRIPT = """
            Kitted.addSlot('kitted_js:token', 2)
            Kitted.addModifier('minecraft:blaze_rod', 'minecraft:generic.max_health', 'js_health', 6, 'add_value')
            Kitted.on('can_equip', e => { if (e.item() == 'minecraft:gold_nugget') e.cancel() })
            Kitted.on('equip', e => { if (e.item() == 'minecraft:blaze_rod') Kitted.addSlot('kitted_js:seen_equip', 1) })
            Kitted.on('tick', e => { throw new Error('broken on purpose (self test)') })
            """;

    private ScriptSelfTest() {
    }

    static void run(MinecraftServer server) {
        KittedScriptApi api = Dev.platform.scriptApi();
        ServerPlayer player = Dev.platform.fakePlayer(server, "script");
        KittedStore.of(player);
        Dev.platform.tick(player);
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
        check("an unknown event is refused", !api.on("nothing", event -> {
        }));
        api.addModifier("minecraft:bone", "minecraft:generic.max_health", "bone", 2, "add_value");

        check("a script puts an item in a slot", api.setEquipped(player, "kitted_test:extra", 0, new ItemStack(Items.BONE))
                && api.isEquipped(player, "minecraft:bone") && api.equipped(player, "kitted_test:extra").size() == 2
                && !api.setEquipped(player, "kitted_test:extra", 2, new ItemStack(Items.BONE)));
        Dev.platform.tick(player);
        check("the equip event and a script modifier run, past a failing tick listener",
                seen.contains("equip minecraft:bone kitted_test:extra") && player.getMaxHealth() == base + 2);

        Slot ring = player.inventoryMenu.slots.get(KittedSlots.START + KittedSlots.CLOTHING);
        check("a ring place takes a nugget", ring.mayPlace(new ItemStack(Items.GOLD_NUGGET)));
        api.on("can_equip", event -> {
            if (event.stack().is(Items.GOLD_NUGGET)) event.cancel();
        });
        check("can_equip can refuse", !ring.mayPlace(new ItemStack(Items.GOLD_NUGGET)));

        Dev.platform.toggle(player, new VisualTogglePayload(1));
        check("the visual event and reads follow the toggle", seen.contains("visual kitted:clothing_chest")
                && api.visualMode(player, "chest").equals("clothing"));
        api.setVisualMode(player, "chest", "armor");
        check("a script sets the visual mode", api.visualMode(player, "chest").equals("armor"));

        api.setEquipped(player, "kitted_test:extra", 0, ItemStack.EMPTY);
        Dev.platform.tick(player);
        check("the unequip event runs and the modifier goes",
                seen.contains("unequip minecraft:bone") && player.getMaxHealth() == base);

        api.clear();
        check("clearing drops the script's slot", !api.slots().contains("kitted_test:extra"));

        if (Dev.platform.modLoaded("modjs")) modjs(server, player, base);
        else check("without ModJS the mod runs and no script slot appears",
                api.slots().stream().noneMatch(slot -> slot.startsWith("kitted_js:")));
    }

    private static void modjs(MinecraftServer server, ServerPlayer player, double base) {
        Path script = Dev.platform.gameDir().resolve("modjs/server_scripts/kitted_selftest.js");
        try {
            Files.createDirectories(script.getParent());
            Files.writeString(script, SCRIPT);
            reload(server);
            check("ModJS: a server script adds a slot", SlotRegistry.all().stream().anyMatch(s -> s.id().equals("kitted_js:token")));
            Dev.platform.scriptApi().setEquipped(player, "kitted_js:token", 0, new ItemStack(Items.BLAZE_ROD));
            Dev.platform.tick(player);
            check("ModJS: the equip event and modifier run, past a throwing listener",
                    Dev.platform.scriptApi().slots().contains("kitted_js:seen_equip") && player.getMaxHealth() == base + 6);
            Slot ring = player.inventoryMenu.slots.get(KittedSlots.START + KittedSlots.CLOTHING);
            check("ModJS: can_equip can refuse", !ring.mayPlace(new ItemStack(Items.GOLD_NUGGET)));

            // Without the script file, a reload must leave nothing of it behind.
            Files.delete(script);
            reload(server);
            check("ModJS: a reload drops what the removed script added",
                    Dev.platform.scriptApi().slots().stream().noneMatch(slot -> slot.startsWith("kitted_js:")));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The command a pack maker uses to reload scripts. */
    private static void reload(MinecraftServer server) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "modjs reload");
    }
}
