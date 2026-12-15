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
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** Development hooks for the self test and the client tests: only built with -PdevTools. */
public final class ForgeDev {
    private ForgeDev() {
    }

    public static void install(IEventBus modBus) {
        // The game test server will not start without a test; the self test runs on server start, before it would.
        modBus.addListener((net.minecraftforge.event.RegisterGameTestsEvent event) -> event.register(PlaceholderTest.class));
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
                player.moveTo(0.5, 64, 0.5, 0.0F, 0.0F);
                return player;
            }

            @Override
            public void sync(ServerPlayer player) {
                EquipmentSync.send(player);
            }

            @Override
            public void tick(ServerPlayer player) {
                MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(player, TickEvent.Phase.END) { });
            }

            @Override
            public void drops(ServerPlayer player, DamageSource source, Collection<ItemEntity> drops) {
                net.minecraftforge.event.ForgeEventFactory.onLivingDrops(player, source, drops, false);
            }

            /** Forge keeps equipment by UUID, so a real respawn needs no copy; these test players have new UUIDs. */
            @Override
            public void clone(ServerPlayer respawned, ServerPlayer original, boolean death) {
                KittedStore.of(respawned).copyFrom(KittedStore.of(original));
                net.minecraftforge.event.ForgeEventFactory.onPlayerClone(respawned, original, death);
            }

            /** Through the saved-data codec, the way the world file does it, and into another UUID. */
            @Override
            public void saveAndLoad(MinecraftServer server, ServerPlayer original, ServerPlayer fresh) {
                CompoundTag tag = PlayerEquipmentData.of(server).save(new CompoundTag(), server.registryAccess());
                PlayerEquipmentData copy = PlayerEquipmentData.load(tag, server.registryAccess());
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
                return ModList.get().isLoaded(id);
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
            MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
                if (event.phase == TickEvent.Phase.END) ShotTour.tick();
            });
        }
        if (!Boolean.getBoolean("kitted.selftest")) return;
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) -> Dev.runServer(event.getServer()));
    }
}
