package com.itmecasey.kitted.fabric.dev;

import java.nio.file.Path;
import java.util.Collection;
import java.util.UUID;

import com.itmecasey.kitted.dev.Dev;
import com.itmecasey.kitted.dev.ShotTour;
import com.itmecasey.kitted.fabric.FabricScripting;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.saved.EquipmentSync;
import com.itmecasey.kitted.saved.PlayerEquipmentData;
import com.itmecasey.kitted.script.KittedScriptApi;
import com.itmecasey.kitted.storage.KittedStore;
import com.itmecasey.kitted.storage.StorageLogic;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Dynamic;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;

/** Development hooks for the self test and the client tests: only built with -PdevTools. */
public final class FabricDev {
    private FabricDev() {
    }

    public static void install() {
        Dev.platform = new Dev.Platform() {
            @Override
            public ServerPlayer fakePlayer(MinecraftServer server, String name) {
                // The world's default may be creative, which changes what a player may pick up; a survival player here.
                ServerPlayer player = new ServerPlayer(server, server.overworld(),
                        new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name), ClientInformation.createDefault()) {
                    @Override
                    public boolean isCreative() {
                        return false;
                    }
                };
                player.snapTo(0.5, 64, 0.5, 0.0F, 0.0F);
                return player;
            }

            @Override
            public void sync(ServerPlayer player) {
                EquipmentSync.send(player);
            }

            @Override
            public void tick(ServerPlayer player) {
                StorageLogic.tick(player, EquipmentSync::send);
            }

            /** The mixin on a player's death does exactly this. */
            @Override
            public void drops(ServerPlayer player, DamageSource source, Collection<ItemEntity> drops) {
                StorageLogic.addDeathDrops(player, drops, EquipmentSync::send);
            }

            /** Equipment is kept by UUID, so a real respawn needs no copy; these test players have new UUIDs. */
            @Override
            public void clone(ServerPlayer respawned, ServerPlayer original, boolean death) {
                KittedStore.of(respawned).copyFrom(KittedStore.of(original));
                ServerPlayerEvents.COPY_FROM.invoker().copyFromPlayer(original, respawned, !death);
            }

            /** Through the saved-data codec, the way the world file does it, and into another UUID. */
            @Override
            public void saveAndLoad(MinecraftServer server, ServerPlayer original, ServerPlayer fresh) {
                var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
                var tag = PlayerEquipmentData.CODEC.encodeStart(ops, PlayerEquipmentData.of(server)).getOrThrow();
                PlayerEquipmentData copy = PlayerEquipmentData.CODEC.parse(new Dynamic<>(ops, tag)).getOrThrow();
                KittedStore.of(fresh).copyFrom(copy.get(original.getUUID(), server.registryAccess()));
            }

            @Override
            public void toggle(ServerPlayer player, VisualTogglePayload payload) {
                StorageLogic.toggle(player, payload, EquipmentSync::send);
            }

            @Override
            public KittedScriptApi scriptApi() {
                return FabricScripting.API;
            }

            @Override
            public boolean modLoaded(String id) {
                return FabricLoader.getInstance().isModLoaded(id);
            }

            @Override
            public Path gameDir() {
                return FabricLoader.getInstance().getGameDir();
            }

            @Override
            public RegistryFriendlyByteBuf buffer(RegistryAccess access) {
                return new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
            }
        };
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT
                && (System.getenv("KITTED_SHOTS") != null || System.getenv("KITTED_PLAYTEST") != null)) {
            Dev.client = FabricDevClient.create();
            ClientTickEvents.END_CLIENT_TICK.register(client -> ShotTour.tick());
        }
        if (!Boolean.getBoolean("kitted.selftest")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(Dev::runServer);
    }
}
