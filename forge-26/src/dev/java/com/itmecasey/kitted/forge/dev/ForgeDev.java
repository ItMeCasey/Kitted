package com.itmecasey.kitted.forge.dev;

import java.nio.file.Path;
import java.util.Collection;
import java.util.UUID;

import com.itmecasey.kitted.dev.Dev;
import com.itmecasey.kitted.dev.ShotTour;
import com.itmecasey.kitted.forge.ForgeScripting;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.saved.EquipmentSync;
import com.itmecasey.kitted.saved.PlayerEquipmentData;
import com.itmecasey.kitted.script.KittedScriptApi;
import com.itmecasey.kitted.storage.KittedStore;
import com.itmecasey.kitted.storage.StorageLogic;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Dynamic;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** Development hooks, built only with -PdevTools. The tests themselves are shared; this says how Forge does the rest. */
public final class ForgeDev {
    private ForgeDev() {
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
                TickEvent.PlayerTickEvent.Post.BUS.post(new TickEvent.PlayerTickEvent.Post(player));
            }

            @Override
            public void drops(ServerPlayer player, DamageSource source, Collection<ItemEntity> drops) {
                ForgeEventFactory.onLivingDrops(player, source, drops, false);
            }

            /** Forge keeps equipment by UUID, so a real respawn needs no copy; these test players have new UUIDs. */
            @Override
            public void clone(ServerPlayer respawned, ServerPlayer original, boolean death) {
                KittedStore.of(respawned).copyFrom(KittedStore.of(original));
                ForgeEventFactory.onPlayerClone(respawned, original, death);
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
                return ForgeScripting.API;
            }

            @Override
            public boolean modLoaded(String id) {
                return ModList.getMods().stream().anyMatch(info -> info.getModId().equals(id));
            }

            @Override
            public Path gameDir() {
                return FMLPaths.GAMEDIR.get();
            }

            @Override
            public RegistryFriendlyByteBuf buffer(RegistryAccess access) {
                return new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
            }
        };
        if (FMLEnvironment.dist == Dist.CLIENT
                && (System.getenv("KITTED_SHOTS") != null || System.getenv("KITTED_PLAYTEST") != null)) {
            Dev.client = ForgeDevClient.create();
            TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post event) -> ShotTour.tick());
        }
        if (!Boolean.getBoolean("kitted.selftest")) return;
        ServerStartedEvent.BUS.addListener((ServerStartedEvent event) -> Dev.runServer(event.getServer()));
    }
}
