package com.itmecasey.kitted.dev;

import java.nio.file.Path;
import java.util.Collection;

import com.itmecasey.kitted.script.KittedScriptApi;
import com.itmecasey.kitted.net.VisualTogglePayload;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;

/** The development tests are shared by the loaders; each loader says how it does the few loader-specific things. */
public final class Dev {
    /** The server side. */
    public interface Platform {
        /** A player with a connection that goes nowhere, like the ones other mods make. */
        ServerPlayer fakePlayer(MinecraftServer server, String name);

        /** Sends the player's equipment to the clients that should have it. */
        void sync(ServerPlayer player);

        /** Fires the loader's event for the end of a player's tick. */
        void tick(ServerPlayer player);

        /** Fires the loader's drops event for a death; the handlers add to {@code drops}. */
        void drops(ServerPlayer player, DamageSource source, Collection<ItemEntity> drops);

        /** Fires the loader's event for a respawn or a return from the End. */
        void clone(ServerPlayer respawned, ServerPlayer original, boolean death);

        /**
         * Saves {@code original} the way the game saves a player and loads it into {@code fresh}, a different player
         * object, as a login does.
         */
        void saveAndLoad(MinecraftServer server, ServerPlayer original, ServerPlayer fresh);

        void toggle(ServerPlayer player, VisualTogglePayload payload);

        KittedScriptApi scriptApi();

        boolean modLoaded(String id);

        Path gameDir();

        RegistryFriendlyByteBuf buffer(RegistryAccess access);
    }

    /** The client side. */
    public interface ClientPlatform {
        /** A left click at the event's point, then its release, through the loader's own screen mouse hooks. */
        void click(Screen screen, double x, double y, int button, int modifiers);
    }

    public static Platform platform;
    public static ClientPlatform client;

    private Dev() {
    }

    /** Runs every server check once the server has started, then stops it. */
    public static void runServer(MinecraftServer server) {
        SelfTest.run(server);
        StorageSelfTest.run(server);
        TrackerSelfTest.run(server);
        MenuSelfTest.run(server);
        ScriptSelfTest.run(server);
        SelfTest.done();
        // A 1.x game test server hangs if it is stopped before its first test tick.
        org.apache.logging.log4j.LogManager.shutdown();
        Runtime.getRuntime().halt(0);
    }
}
