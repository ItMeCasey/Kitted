package com.itmecasey.kitted.neoforge.dev;

import java.nio.file.Path;
import java.util.Collection;
import java.util.UUID;

import com.itmecasey.kitted.dev.Dev;
import com.itmecasey.kitted.dev.ShotTour;
import com.itmecasey.kitted.neoforge.KittedScripting;
import com.itmecasey.kitted.neoforge.StorageEvents;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.storage.StorageLogic;
import com.itmecasey.kitted.script.KittedScriptApi;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** Development hooks, built only with -PdevTools. The tests themselves are shared; this says how NeoForge does the rest. */
public final class NeoForgeDev {
    private NeoForgeDev() {
    }

    public static void install() {
        Dev.platform = new Dev.Platform() {
            @Override
            public ServerPlayer fakePlayer(MinecraftServer server, String name) {
                return FakePlayerFactory.get(server.overworld(),
                        new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
            }

            @Override
            public void sync(ServerPlayer player) {
                StorageEvents.sync(player);
            }

            @Override
            public void tick(ServerPlayer player) {
                EventHooks.firePlayerTickPost(player);
            }

            @Override
            public void drops(ServerPlayer player, DamageSource source, Collection<ItemEntity> drops) {
                CommonHooks.onLivingDrops(player, source, drops, false);
            }

            @Override
            public void clone(ServerPlayer respawned, ServerPlayer original, boolean death) {
                EventHooks.onPlayerClone(respawned, original, death);
            }

            @Override
            public void saveAndLoad(MinecraftServer server, ServerPlayer original, ServerPlayer fresh) {
                TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
                original.saveWithoutId(output);
                fresh.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), output.buildResult()));
            }

            @Override
            public void toggle(ServerPlayer player, VisualTogglePayload payload) {
                StorageLogic.toggle(player, payload, p -> {
                    if (p.connection != null) StorageEvents.sync(p);
                });
            }

            @Override
            public KittedScriptApi scriptApi() {
                return KittedScripting.API;
            }

            @Override
            public boolean modLoaded(String id) {
                return ModList.get().isLoaded(id);
            }

            @Override
            public Path gameDir() {
                return FMLPaths.GAMEDIR.get();
            }

            @Override
            public RegistryFriendlyByteBuf buffer(RegistryAccess access) {
                return new RegistryFriendlyByteBuf(Unpooled.buffer(), access, ConnectionType.NEOFORGE);
            }
        };
        if (FMLEnvironment.getDist() == Dist.CLIENT
                && (System.getenv("KITTED_SHOTS") != null || System.getenv("KITTED_PLAYTEST") != null)) {
            Dev.client = NeoForgeDevClient.create();
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ShotTour.tick());
        }
        if (!Boolean.getBoolean("kitted.selftest")) return;
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> Dev.runServer(event.getServer()));
    }
}
