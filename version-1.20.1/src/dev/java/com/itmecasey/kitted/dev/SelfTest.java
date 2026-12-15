package com.itmecasey.kitted.dev;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.itmecasey.kitted.plugin.BehaviorRegistry;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.slot.SlotType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Headless check on a real server. Prints SELFTEST lines ending with {@code SELFTEST DONE failures=N}. */
public final class SelfTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("Kitted");
    private static int failures;

    private SelfTest() {
    }

    public static void run(MinecraftServer server) {
        check("ships seven slots, plus the plugin's", ids().equals(List.of("kitted:ring", "kitted:neck", "kitted:back",
                "kitted:belt", "kitted:wrist", "kitted:charm", "kitted:cape", "kitted_dev:trinket")));
        check("a failed plugin leaves nothing behind", find("kitted_broken:half") == null);
        check("plugin behavior is registered", BehaviorRegistry.get(new ItemStack(Items.STICK)).orElse(null) == DevPlugin.STICK);
        check("no slot shows without items", SlotRegistry.visible().isEmpty());

        addExamplePack(server);
        check("a datapack adds to a shipped slot", find("kitted:ring") != null && find("kitted:ring").size() == 3);
        check("the shipped icon and priority stay", find("kitted:ring").icon().equals("kitted:slot/ring")
                && find("kitted:ring").priority() == 70);
        check("only the tagged slot shows", SlotRegistry.visible().stream().map(SlotType::id).toList()
                .equals(List.of("kitted:ring")));
    }

    public static void done() {
        LOGGER.info("SELFTEST DONE failures={}", failures);
    }

    /** The datapack from docs/examples, written into the world and enabled with a real reload. */
    private static void addExamplePack(MinecraftServer server) {
        Path pack = server.getWorldPath(LevelResource.DATAPACK_DIR).resolve("kitted-example");
        Path source = Path.of(System.getProperty("kitted.examplePack"));
        try (var files = Files.walk(source)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                // 1.20.1 keeps item tags in tags/items.
                Path target = pack.resolve(source.relativize(file).toString().replace('\\', '/').replace("tags/item/", "tags/items/"));
                Files.createDirectories(target.getParent());
                Files.write(target, Files.readAllBytes(file));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        try {
            Files.writeString(pack.resolve("pack.mcmeta"), com.itmecasey.kitted.compat.McCompat.packMeta("Kitted example"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.getPackRepository().reload();
        List<String> selected = new ArrayList<>(server.getPackRepository().getSelectedIds());
        if (!selected.contains("file/kitted-example")) selected.add("file/kitted-example");
        CompletableFuture<Void> reload = server.reloadResources(selected);
        server.managedBlock(reload::isDone);
        reload.join();
    }

    private static List<String> ids() {
        return SlotRegistry.all().stream().map(SlotType::id).toList();
    }

    private static SlotType find(String id) {
        return SlotRegistry.all().stream().filter(slot -> slot.id().equals(id)).findFirst().orElse(null);
    }

    public static void check(String name, boolean ok) {
        if (ok) {
            LOGGER.info("SELFTEST PASS {}", name);
        } else {
            failures++;
            LOGGER.error("SELFTEST FAIL {} (visible {}, all {})", name, SlotRegistry.visible(), SlotRegistry.all());
        }
    }
}
