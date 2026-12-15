package com.itmecasey.kitted.script;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.logging.Logger;

/**
 * KubeJS support without a compile dependency: when KubeJS is installed, a small startup script is written once that puts
 * the same API in {@code global.Kitted}. An existing file is never overwritten.
 */
public final class KubeJsBridge {
    private static final Logger LOG = Logger.getLogger("Kitted");

    private KubeJsBridge() {
    }

    public static boolean present() {
        for (String name : new String[] {"dev.latvian.mods.kubejs.KubeJS", "dev.latvian.mods.kubejs.KubeJSPlugin"}) {
            try {
                Class.forName(name, false, KubeJsBridge.class.getClassLoader());
                return true;
            } catch (ClassNotFoundException | LinkageError e) {
                // try the next name
            }
        }
        return false;
    }

    /** @param holder the class whose static {@code API} field is the global */
    public static String script(String holder) {
        return "// Written by Kitted. Existing files are never overwritten.\n"
                + "// Use global.Kitted from server scripts. See the Scripting page of the Kitted wiki.\n"
                + "global.Kitted = Java.loadClass('" + holder + "').API\n";
    }

    public static boolean writeHelper(Path gameDir, String holder) {
        Path file = gameDir.resolve("kubejs").resolve("startup_scripts").resolve("kitted.js");
        try {
            if (Files.exists(file)) return Files.isRegularFile(file);
            Files.createDirectories(file.getParent());
            Files.writeString(file, script(holder), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            return true;
        } catch (FileAlreadyExistsException e) {
            return Files.isRegularFile(file);
        } catch (IOException e) {
            LOG.warning("Kitted: could not write the KubeJS helper script: " + e);
            return false;
        }
    }
}
