package com.itmecasey.kitted.script;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Neither ModJS nor KubeJS is on the test classpath. The server self test covers running with ModJS. */
class BridgeTest {
    @Test
    void withoutModJsNothingIsInstalledAndNothingFails() {
        assertFalse(ModJsBridge.install(type -> {
            throw new AssertionError("no script environment exists to ask for");
        }));
    }

    @Test
    void kubeJsIsReportedAbsent() {
        assertFalse(KubeJsBridge.present());
    }

    @Test
    void theHelperIsWrittenOnceAndNeverOverwritten(@TempDir Path game) throws IOException {
        Path file = game.resolve("kubejs/startup_scripts/kitted.js");
        assertTrue(KubeJsBridge.writeHelper(game, "a.b.Holder"));
        assertEquals(KubeJsBridge.script("a.b.Holder"), Files.readString(file));
        assertTrue(Files.readString(file).contains("global.Kitted = Java.loadClass('a.b.Holder').API"));

        Files.writeString(file, "// mine");
        assertTrue(KubeJsBridge.writeHelper(game, "a.b.Holder"));
        assertEquals("// mine", Files.readString(file));
    }

    @Test
    void aFolderInTheWayIsReported(@TempDir Path game) throws IOException {
        Files.createDirectories(game.resolve("kubejs/startup_scripts/kitted.js"));
        assertFalse(KubeJsBridge.writeHelper(game, "a.b.Holder"));
    }
}
