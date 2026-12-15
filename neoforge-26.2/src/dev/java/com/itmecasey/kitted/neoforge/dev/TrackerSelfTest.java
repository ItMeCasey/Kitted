package com.itmecasey.kitted.neoforge.dev;

import static com.itmecasey.kitted.dev.SelfTest.check;

import java.util.ArrayList;
import java.util.UUID;

import com.itmecasey.kitted.dev.DevPlugin;
import com.itmecasey.kitted.neoforge.KittedAttachments;
import com.itmecasey.kitted.net.SlotsPayload;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.storage.SlotRules;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.network.connection.ConnectionType;

/**
 * Equip events, modifiers and the sync codecs. Players are ticked through NeoForge's own tick event. Delivery to a real
 * client is not covered here: these players have no connection, so nothing is sent.
 */
final class TrackerSelfTest {
    private static final Identifier RING = Identifier.parse("kitted:ring");

    private TrackerSelfTest() {
    }

    static void run(MinecraftServer server) {
        ServerPlayer player = player(server, "tracked");
        KittedInventory inventory = player.getData(KittedAttachments.INVENTORY);
        tick(player);
        DevPlugin.equipped = DevPlugin.unequipped = DevPlugin.ticked = 0;

        ItemStack stick = new ItemStack(Items.STICK);
        inventory.set(RING, 0, stick);
        tick(player);
        check("equipping runs the event, the tick and the modifier",
                DevPlugin.equipped == 1 && DevPlugin.ticked == 1 && player.getMaxHealth() == 24);
        tick(player);
        check("modifiers do not stack over ticks", DevPlugin.equipped == 1 && DevPlugin.ticked == 2 && player.getMaxHealth() == 24);

        stick.set(DataComponents.CUSTOM_NAME, Component.literal("Named"));
        tick(player);
        check("a stack changing itself is not a new equip", DevPlugin.equipped == 1 && DevPlugin.unequipped == 0);

        inventory.set(RING, 1, new ItemStack(Items.STICK));
        tick(player);
        check("two of one item both count", DevPlugin.equipped == 2 && player.getMaxHealth() == 28);

        inventory.set(RING, 0, ItemStack.EMPTY);
        tick(player);
        check("unequipping removes its modifier", DevPlugin.unequipped == 1 && player.getMaxHealth() == 24);

        inventory.tracker().invalidate();
        tick(player);
        check("a reload reapplies without events", DevPlugin.equipped == 2 && DevPlugin.unequipped == 1 && player.getMaxHealth() == 24);

        player.setHealth(player.getMaxHealth());
        tick(player);
        ServerPlayer relogged = player(server, "relogged");
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
        player.saveWithoutId(output);
        relogged.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), output.buildResult()));
        tick(relogged);
        check("a login applies modifiers without equip events", DevPlugin.equipped == 2 && relogged.getMaxHealth() == 24);
        check("health above the base maximum survives a login", relogged.getHealth() == 24);

        CommonHooks.onLivingDrops(player, player.damageSources().generic(), new ArrayList<ItemEntity>(), false);
        check("death unequips at once", DevPlugin.unequipped == 2 && player.getMaxHealth() == 20);

        codecs(server);
    }

    private static void codecs(MinecraftServer server) {
        KittedInventory sent = new KittedInventory();
        sent.set(RING, 2, new ItemStack(Items.GOLD_NUGGET));
        sent.setVisualModeMask(0b0110);
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess(),
                ConnectionType.NEOFORGE);
        KittedInventory.STREAM_CODEC.encode(buffer, sent);
        KittedInventory received = KittedInventory.STREAM_CODEC.decode(buffer);
        check("stacks and visual mode cross the codec",
                received.get(RING, 2).is(Items.GOLD_NUGGET) && received.visualModeMask() == 0b0110);

        SlotsPayload.CODEC.encode(buffer, new SlotsPayload(SlotRegistry.all()));
        SlotRegistry.setClient(SlotsPayload.CODEC.decode(buffer).slots());
        check("the client gets the slot sizes", SlotRules.size(RING, true) == 3 && SlotRegistry.all(true).equals(SlotRegistry.all()));

        KittedInventory toggled = new KittedInventory();
        new VisualTogglePayload(VisualTogglePayload.GLOBAL).apply(toggled);
        check("the toggle request changes the mask, a bad one does not",
                toggled.visualModeMask() == 0b01010101 && !new VisualTogglePayload(9).apply(toggled));
    }

    private static void tick(ServerPlayer player) {
        EventHooks.firePlayerTickPost(player);
    }

    private static ServerPlayer player(MinecraftServer server, String name) {
        ServerPlayer player = new ServerPlayer(server, server.overworld(),
                new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name), ClientInformation.createDefault());
        player.snapTo(0.5, 64, 0.5, 0.0F, 0.0F);
        return player;
    }
}
