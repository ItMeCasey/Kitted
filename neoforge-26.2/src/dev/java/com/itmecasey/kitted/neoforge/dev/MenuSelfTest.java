package com.itmecasey.kitted.neoforge.dev;

import static com.itmecasey.kitted.dev.SelfTest.check;

import java.util.UUID;

import com.itmecasey.kitted.menu.KittedMenu;
import com.itmecasey.kitted.neoforge.KittedAttachments;
import com.itmecasey.kitted.neoforge.KittedMenus;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.storage.KittedInventory;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** The menu's rules on a real server, after the example datapack (three ring places for gold nuggets). */
final class MenuSelfTest {
    private static final Identifier RING = Identifier.parse("kitted:ring");
    private static final Identifier HAT = Identifier.parse("kitted:clothing_head");

    private MenuSelfTest() {
    }

    static void run(MinecraftServer server) {
        ServerPlayer player = FakePlayerFactory.get(server.overworld(),
                new GameProfile(UUID.nameUUIDFromBytes("menu".getBytes()), "menu"));
        KittedInventory equipped = player.getData(KittedAttachments.INVENTORY);
        KittedMenu menu = new KittedMenu(KittedMenus.INVENTORY.get(), 1, player.getInventory(), SlotRegistry.visible(),
                () -> player.getData(KittedAttachments.INVENTORY));

        check("the menu has armor, clothing, inventory, offhand and three ring places", menu.slots.size() == 53);

        int main = KittedMenu.MAIN_START;
        menu.slots.get(main).set(new ItemStack(Items.DIAMOND_HELMET));
        menu.quickMoveStack(player, main);
        check("shift click puts armor on", player.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET)
                && menu.slots.get(main).getItem().isEmpty());
        menu.quickMoveStack(player, KittedMenu.ARMOR_START);
        check("shift click takes armor off", player.getItemBySlot(EquipmentSlot.HEAD).isEmpty());
        clear(menu);

        menu.slots.get(main).set(new ItemStack(Items.LEATHER_HELMET));
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        menu.quickMoveStack(player, main);
        check("with armor on, a tagged item goes to its clothing place", equipped.get(HAT, 0).is(Items.LEATHER_HELMET));
        check("clothing places take only tagged items",
                !menu.slots.get(KittedMenu.CLOTHING_START).mayPlace(new ItemStack(Items.DIAMOND_HELMET))
                        && !menu.slots.get(KittedMenu.CLOTHING_START + 1).mayPlace(new ItemStack(Items.LEATHER_HELMET)));
        clear(menu);

        menu.slots.get(main).set(new ItemStack(Items.GOLD_NUGGET, 5));
        // A real click repeats the move while items are left.
        menu.clicked(main, 0, ContainerInput.QUICK_MOVE, player);
        check("an accessory place holds one, shift click fills each in turn and keeps the rest", equipped.get(RING, 0).getCount() == 1
                && equipped.get(RING, 1).getCount() == 1 && equipped.get(RING, 2).getCount() == 1
                && player.getInventory().countItem(Items.GOLD_NUGGET) == 2);

        ItemStack bound = new ItemStack(Items.GOLD_NUGGET);
        bound.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.BINDING_CURSE), 1);
        equipped.set(RING, 0, bound);
        check("Curse of Binding holds an accessory", !menu.slots.get(KittedMenu.ACCESSORY_START).mayPickup(player)
                && menu.quickMoveStack(player, KittedMenu.ACCESSORY_START).isEmpty() && equipped.get(RING, 0).is(Items.GOLD_NUGGET));
        clear(menu);

        menu.slots.get(KittedMenu.GRID_START).set(new ItemStack(Items.OAK_LOG));
        check("the grid crafts", menu.slots.get(KittedMenu.RESULT).getItem().is(Items.OAK_PLANKS));
        menu.quickMoveStack(player, KittedMenu.RESULT);
        check("shift click takes the whole result", player.getInventory().countItem(Items.OAK_PLANKS) == 4
                && menu.slots.get(KittedMenu.GRID_START).getItem().isEmpty());

        player.setHealth(0);
        check("a death does not close the menu", menu.stillValid(player));
        player.setHealth(20);

        menu.slots.get(KittedMenu.GRID_START).set(new ItemStack(Items.APPLE));
        menu.removed(player);
        check("closing returns what was in the grid", player.getInventory().countItem(Items.APPLE) == 1);
    }

    /** Empties what a step used, so that the next one starts clean. */
    private static void clear(KittedMenu menu) {
        for (int i = KittedMenu.ARMOR_START; i < menu.slots.size(); i++) menu.slots.get(i).set(ItemStack.EMPTY);
    }
}
