package com.itmecasey.kitted.neoforge.dev;

import static com.itmecasey.kitted.dev.SelfTest.check;

import java.util.UUID;

import com.itmecasey.kitted.menu.KittedSlots;
import com.itmecasey.kitted.menu.PopoverState;
import com.itmecasey.kitted.neoforge.KittedAttachments;
import com.itmecasey.kitted.storage.KittedInventory;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * The popover's slots in the vanilla inventory menu, on a real server, after the example datapack (three ring places for
 * gold nuggets; leather helmets are tagged for the hat place by the dev resources).
 */
final class MenuSelfTest {
    private static final Identifier RING = Identifier.parse("kitted:ring");
    private static final Identifier HAT = Identifier.parse("kitted:clothing_head");
    private static final int HAT_SLOT = KittedSlots.START;
    private static final int RING_SLOT = KittedSlots.START + KittedSlots.CLOTHING;

    private MenuSelfTest() {
    }

    static void run(MinecraftServer server) {
        ServerPlayer player = FakePlayerFactory.get(server.overworld(),
                new GameProfile(UUID.nameUUIDFromBytes("menu".getBytes()), "menu"));
        KittedInventory equipped = player.getData(KittedAttachments.INVENTORY);
        InventoryMenu menu = player.inventoryMenu;

        check("vanilla's 46 slots are where they were and ours follow",
                menu.slots.size() == KittedSlots.START + KittedSlots.COUNT && KittedSlots.START == 46
                        && menu.slots.get(45).getClass() != menu.slots.get(HAT_SLOT).getClass());
        check("places are four clothing and three rings", KittedSlots.places(false).size() == 7);
        check("a number with no place takes and gives nothing", !menu.slots.get(KittedSlots.START + 30).mayPlace(
                new ItemStack(Items.GOLD_NUGGET)) && menu.slots.get(KittedSlots.START + 30).getItem().isEmpty());

        // Popover closed: shift click is vanilla's alone.
        PopoverState.set(player, false);
        menu.slots.get(9).set(new ItemStack(Items.LEATHER_HELMET));
        menu.clicked(9, 0, ContainerInput.QUICK_MOVE, player);
        check("with the popover closed a tagged item is not equipped", equipped.get(HAT, 0).isEmpty());
        clear(menu);

        PopoverState.set(player, true);
        menu.slots.get(9).set(new ItemStack(Items.DIAMOND_HELMET));
        menu.clicked(9, 0, ContainerInput.QUICK_MOVE, player);
        check("armor with a free armor slot still goes to vanilla's armor slot",
                player.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET));
        clear(menu);

        menu.slots.get(9).set(new ItemStack(Items.LEATHER_HELMET));
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        menu.clicked(9, 0, ContainerInput.QUICK_MOVE, player);
        check("with the popover open a tagged item goes to its clothing place", equipped.get(HAT, 0).is(Items.LEATHER_HELMET));
        check("clothing places take only tagged items", !menu.slots.get(HAT_SLOT).mayPlace(new ItemStack(Items.DIAMOND_HELMET))
                && !menu.slots.get(HAT_SLOT + 1).mayPlace(new ItemStack(Items.LEATHER_HELMET)));
        menu.clicked(HAT_SLOT, 0, ContainerInput.QUICK_MOVE, player);
        check("shift click on a clothing place sends it back", equipped.get(HAT, 0).isEmpty()
                && player.getInventory().countItem(Items.LEATHER_HELMET) == 1);
        clear(menu);

        menu.slots.get(9).set(new ItemStack(Items.GOLD_NUGGET, 5));
        // A real click repeats the move while items are left.
        menu.clicked(9, 0, ContainerInput.QUICK_MOVE, player);
        check("a place holds one, shift click fills each in turn and keeps the rest", equipped.get(RING, 0).getCount() == 1
                && equipped.get(RING, 1).getCount() == 1 && equipped.get(RING, 2).getCount() == 1
                && player.getInventory().countItem(Items.GOLD_NUGGET) == 2);

        check("double click gathering leaves our places alone",
                !((AbstractContainerMenu) menu).canTakeItemForPickAll(new ItemStack(Items.GOLD_NUGGET), menu.slots.get(RING_SLOT)));

        ItemStack bound = new ItemStack(Items.GOLD_NUGGET);
        bound.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.BINDING_CURSE), 1);
        equipped.set(RING, 0, bound);
        menu.clicked(RING_SLOT, 0, ContainerInput.QUICK_MOVE, player);
        check("Curse of Binding holds an accessory", !menu.slots.get(RING_SLOT).mayPickup(player)
                && equipped.get(RING, 0).is(Items.GOLD_NUGGET));
        clear(menu);

        player.setHealth(0);
        check("a death does not close the inventory menu", menu.stillValid(player));
        player.setHealth(20);
        PopoverState.forget(player.getUUID());
    }

    /** Empties what a step used, so that the next one starts clean. */
    private static void clear(InventoryMenu menu) {
        for (int i = 5; i < menu.slots.size(); i++) menu.slots.get(i).set(ItemStack.EMPTY);
    }
}
