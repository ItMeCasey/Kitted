package com.itmecasey.kitted.neoforge.dev;

import static com.itmecasey.kitted.dev.SelfTest.check;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.itmecasey.kitted.api.AccessoryHelper;
import com.itmecasey.kitted.neoforge.KittedAttachments;
import com.itmecasey.kitted.neoforge.StorageEvents;
import com.itmecasey.kitted.storage.KittedInventory;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;

/**
 * Storage on a real server, with players that have no connection. Runs after the shared test, which added the example
 * datapack (three ring places, gold nuggets allowed). Death drops and respawn go through NeoForge's own event hooks.
 */
final class StorageSelfTest {
    private static final Identifier RING = Identifier.parse("kitted:ring");
    private static final Identifier CAPE = Identifier.parse("kitted:cape");
    private static final Identifier HAT = Identifier.parse("kitted:clothing_head");

    private static MinecraftServer server;

    private StorageSelfTest() {
    }

    static void run(MinecraftServer running) {
        server = running;
        ServerPlayer player = player("wearer");
        check("an empty player reads three empty ring places", AccessoryHelper.getEquipped(player, RING).size() == 3
                && AccessoryHelper.getEquipped(player, RING).stream().allMatch(ItemStack::isEmpty));
        check("an unknown slot reads nothing", AccessoryHelper.getEquipped(player, Identifier.parse("kitted:nope")).isEmpty());

        KittedInventory inventory = dress(player);
        check("the helper reads what is equipped", AccessoryHelper.getEquipped(player, RING).get(1).is(Items.GOLD_NUGGET)
                && AccessoryHelper.getEquipped(player, HAT).get(0).is(Items.LEATHER_HELMET));

        ServerPlayer loaded = reload(player);
        KittedInventory saved = loaded.getData(KittedAttachments.INVENTORY);
        check("items and visual mode survive a save", saved.get(RING, 1).is(Items.GOLD_NUGGET)
                && saved.get(HAT, 0).is(Items.LEATHER_HELMET) && saved.visualModeMask() == inventory.visualModeMask());

        inventory.set(RING, 5, new ItemStack(Items.GOLD_NUGGET));
        inventory.set(CAPE, 0, new ItemStack(Items.DIRT));
        StorageEvents.reclaim(player);
        check("misplaced stacks go back to the player", inventory.get(RING, 5).isEmpty() && inventory.get(CAPE, 0).isEmpty()
                && player.getInventory().countItem(Items.GOLD_NUGGET) == 1 && player.getInventory().countItem(Items.DIRT) == 1);
        check("fitting stacks stay", inventory.get(RING, 1).is(Items.GOLD_NUGGET) && inventory.get(HAT, 0).is(Items.LEATHER_HELMET));

        ServerPlayer crowded = player("crowded");
        crowded.getAbilities().instabuild = true;
        for (int i = 0; i < 36; i++) crowded.getInventory().setItem(i, new ItemStack(Items.STONE));
        crowded.getData(KittedAttachments.INVENTORY).set(CAPE, 0, new ItemStack(Items.DIRT));
        StorageEvents.reclaim(crowded);
        check("a creative player with no room gets the stack dropped, not deleted", server.overworld()
                .getEntitiesOfClass(ItemEntity.class, crowded.getBoundingBox().inflate(8))
                .stream().anyMatch(item -> item.getItem().is(Items.DIRT)));

        keepInventory(true);
        check("keepInventory drops nothing", die(player).isEmpty() && inventory.get(RING, 1).is(Items.GOLD_NUGGET));
        KittedInventory kept = respawn(player).getData(KittedAttachments.INVENTORY);
        check("keepInventory respawns with the items", kept.get(RING, 1).is(Items.GOLD_NUGGET)
                && kept.get(HAT, 0).is(Items.LEATHER_HELMET) && kept.visualModeMask() == inventory.visualModeMask());

        keepInventory(false);
        ItemStack cursed = new ItemStack(Items.GOLD_NUGGET);
        cursed.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.VANISHING_CURSE), 1);
        inventory.set(RING, 2, cursed);
        List<ItemStack> drops = die(player);
        check("death drops the stacks but not a cursed one", drops.size() == 2
                && drops.stream().anyMatch(stack -> stack.is(Items.GOLD_NUGGET) && !stack.isEnchanted())
                && drops.stream().anyMatch(stack -> stack.is(Items.LEATHER_HELMET)));
        KittedInventory after = respawn(player).getData(KittedAttachments.INVENTORY);
        check("a normal death respawns with visual mode only", after.get(RING, 1).isEmpty() && after.get(RING, 2).isEmpty()
                && after.get(HAT, 0).isEmpty() && after.visualModeMask() == inventory.visualModeMask());
    }

    private static KittedInventory dress(ServerPlayer player) {
        KittedInventory inventory = player.getData(KittedAttachments.INVENTORY);
        inventory.set(RING, 1, new ItemStack(Items.GOLD_NUGGET));
        inventory.set(HAT, 0, new ItemStack(Items.LEATHER_HELMET));
        inventory.setVisualModeMask(0b1001);
        return inventory;
    }

    private static ServerPlayer player(String name) {
        ServerPlayer player = new ServerPlayer(server, server.overworld(),
                new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name), ClientInformation.createDefault());
        player.snapTo(0.5, 64, 0.5, 0.0F, 0.0F);
        return player;
    }

    private static ServerPlayer reload(ServerPlayer player) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
        player.saveWithoutId(output);
        ServerPlayer loaded = player("loaded");
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), output.buildResult()));
        return loaded;
    }

    private static List<ItemStack> die(ServerPlayer player) {
        List<ItemEntity> drops = new ArrayList<>();
        CommonHooks.onLivingDrops(player, player.damageSources().generic(), drops, false);
        return drops.stream().map(ItemEntity::getItem).toList();
    }

    private static ServerPlayer respawn(ServerPlayer original) {
        ServerPlayer player = player("respawned");
        EventHooks.onPlayerClone(player, original, true);
        return player;
    }

    private static void keepInventory(boolean value) {
        server.overworld().getGameRules().set(GameRules.KEEP_INVENTORY, value, server);
    }
}
