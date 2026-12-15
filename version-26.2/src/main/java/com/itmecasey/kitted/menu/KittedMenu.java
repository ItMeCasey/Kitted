package com.itmecasey.kitted.menu;

import java.util.ArrayList;
import java.util.List;

import com.itmecasey.kitted.slot.SlotType;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.visual.BodyPart;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ArmorSlot;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The player inventory with armor, clothing and accessory places. Both sides hold every slot all the time; the client
 * only chooses which are shown and where, through {@link #show}.
 */
public final class KittedMenu extends AbstractCraftingMenu {
    public enum Tab {
        EQUIPMENT, ACCESSORIES, CRAFTING
    }

    public static final int RESULT = 0;
    public static final int GRID_START = 1;
    public static final int ARMOR_START = 5;
    public static final int CLOTHING_START = 9;
    public static final int MAIN_START = 13;
    public static final int HOTBAR_START = 40;
    public static final int OFFHAND = 49;
    public static final int ACCESSORY_START = 50;

    public static final int ACCESSORY_COLUMNS = 4;
    public static final int ACCESSORY_ROWS = 4;

    private static final EquipmentSlot[] ARMOR =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Identifier[] ARMOR_ICONS = {InventoryMenu.EMPTY_ARMOR_SLOT_HELMET,
            InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
            InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS};

    private final Player owner;
    private final List<SlotType> slotTypes;
    private Tab tab = Tab.EQUIPMENT;
    private int scrollRow;

    public KittedMenu(MenuType<?> type, int containerId, Inventory inventory, List<SlotType> slotTypes,
            java.util.function.Supplier<KittedInventory> equipped) {
        super(type, containerId, 2, 2);
        this.owner = inventory.player;
        this.slotTypes = List.copyOf(slotTypes);

        addSlot(new ResultSlot(owner, craftSlots, resultSlots, 0, 0, 0) {
            @Override
            public boolean isActive() {
                return craftingShown();
            }
        });
        for (int i = 0; i < 4; i++) {
            addSlot(new Slot(craftSlots, i, 0, 0) {
                @Override
                public boolean isActive() {
                    return craftingShown();
                }
            });
        }
        for (int i = 0; i < 4; i++) {
            addSlot(new ArmorSlot(inventory, owner, ARMOR[i], 39 - i, 8, 8 + i * 18, ARMOR_ICONS[i]) {
                @Override
                public boolean isActive() {
                    return !owner.level().isClientSide() || tab == Tab.EQUIPMENT;
                }
            });
        }
        List<EquippedContainer.Place> clothing = new ArrayList<>();
        for (BodyPart part : BodyPart.values()) {
            clothing.add(new EquippedContainer.Place(Identifier.parse(part.clothingSlotId()), 0));
        }
        addEquipped(new EquippedContainer(clothing, equipped), clothing, i -> "kitted:slot/clothing");
        addStandardInventorySlots(inventory, 8, 84);
        addSlot(new Slot(inventory, 40, 0, 0) {
            @Override
            public void setByPlayer(ItemStack stack, ItemStack previous) {
                owner.onEquipItem(EquipmentSlot.OFFHAND, previous, stack);
                super.setByPlayer(stack, previous);
            }

            @Override
            public Identifier getNoItemIcon() {
                return InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD;
            }

            @Override
            public boolean isActive() {
                return !owner.level().isClientSide() || tab == Tab.EQUIPMENT;
            }
        });
        List<EquippedContainer.Place> accessories = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        for (SlotType slot : this.slotTypes) {
            for (int index = 0; index < slot.size(); index++) {
                accessories.add(new EquippedContainer.Place(Identifier.parse(slot.id()), index));
                icons.add(slot.icon());
            }
        }
        addEquipped(new EquippedContainer(accessories, equipped), accessories, icons::get);
        layout();
    }

    private void addEquipped(Container container, List<EquippedContainer.Place> places,
            java.util.function.IntFunction<String> icon) {
        for (int i = 0; i < places.size(); i++) {
            addSlot(new EquipmentSlotView(this, container, i, owner, places.get(i), icon.apply(i)));
        }
    }

    /** The accessory slot types this menu was opened with, in screen order. */
    public List<SlotType> slotTypes() {
        return slotTypes;
    }

    public Tab tab() {
        return tab;
    }

    public int scrollRow() {
        return scrollRow;
    }

    /** Rows that do not fit on screen. */
    public int maxScrollRow() {
        int rows = (slots.size() - ACCESSORY_START + ACCESSORY_COLUMNS - 1) / ACCESSORY_COLUMNS;
        return Math.max(0, rows - ACCESSORY_ROWS);
    }

    /** Client side: picks the visible tab and scroll position and moves the slots there. */
    public void show(Tab tab, int scrollRow) {
        this.tab = tab;
        this.scrollRow = Math.max(0, Math.min(scrollRow, maxScrollRow()));
        layout();
    }

    boolean shows(Slot slot) {
        if (!owner.level().isClientSide()) return true;
        int accessory = slot.index - ACCESSORY_START;
        if (accessory < 0) return tab == Tab.EQUIPMENT;
        int row = accessory / ACCESSORY_COLUMNS - scrollRow;
        return tab == Tab.ACCESSORIES && row >= 0 && row < ACCESSORY_ROWS;
    }

    private boolean craftingShown() {
        return !owner.level().isClientSide() || tab != Tab.ACCESSORIES;
    }

    private void layout() {
        boolean crafting = tab == Tab.CRAFTING;
        int gridX = crafting ? 62 : 134;
        int gridY = crafting ? 26 : 8;
        move(RESULT, crafting ? 124 : 134, crafting ? 35 : 50);
        for (int i = 0; i < 4; i++) {
            move(GRID_START + i, gridX + i % 2 * 18, gridY + i / 2 * 18);
            move(ARMOR_START + i, 22, 8 + i * 18);
            move(CLOTHING_START + i, 42, 8 + i * 18);
        }
        move(OFFHAND, 152, 62);
        for (int i = ACCESSORY_START; i < slots.size(); i++) {
            int accessory = i - ACCESSORY_START;
            move(i, 8 + accessory % ACCESSORY_COLUMNS * 18,
                    8 + (accessory / ACCESSORY_COLUMNS - scrollRow) * 18);
        }
    }

    private void move(int index, int x, int y) {
        Slot slot = slots.get(index);
        // Made writable by the access transformer.
        slot.x = x;
        slot.y = y;
    }

    @Override
    public void slotsChanged(Container container) {
        if (owner.level() instanceof ServerLevel level) {
            CraftingMenu.slotChangedCraftingGrid(this, level, owner, craftSlots, resultSlots, null);
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        resultSlots.clearContent();
        if (!player.level().isClientSide()) clearContainer(player, craftSlots);
    }

    @Override
    public boolean stillValid(Player player) {
        // As the vanilla inventory: closing on death would move the cursor and grid into an inventory already dropped,
        // and they would be lost. The game drops them itself when the dead player is removed.
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        boolean inventory = slotIndex >= MAIN_START && slotIndex < OFFHAND;
        boolean moved;
        if (slotIndex == RESULT) {
            moved = moveItemStackTo(stack, MAIN_START, OFFHAND, true);
            if (moved) slot.onQuickCraft(stack, original);
        } else if (!inventory) {
            moved = moveItemStackTo(stack, MAIN_START, OFFHAND, false);
        } else {
            moved = equip(player, stack)
                    || (slotIndex < HOTBAR_START
                            ? moveItemStackTo(stack, HOTBAR_START, OFFHAND, false)
                            : moveItemStackTo(stack, MAIN_START, HOTBAR_START, false));
        }
        if (!moved) return ItemStack.EMPTY;

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY, original);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        if (slotIndex == RESULT) player.drop(stack, false);
        return original;
    }

    /** Armor first, then clothing, then accessories, then the offhand. Only into empty places. */
    private boolean equip(Player player, ItemStack stack) {
        EquipmentSlot wanted = player.getEquipmentSlotForItem(stack);
        for (int i = 0; i < 4; i++) {
            if (ARMOR[i] == wanted && moveIntoEmpty(stack, ARMOR_START + i)) return true;
        }
        for (int i = CLOTHING_START; i < MAIN_START; i++) if (moveIntoEmpty(stack, i)) return true;
        for (int i = ACCESSORY_START; i < slots.size(); i++) if (moveIntoEmpty(stack, i)) return true;
        return wanted == EquipmentSlot.OFFHAND && moveIntoEmpty(stack, OFFHAND);
    }

    private boolean moveIntoEmpty(ItemStack stack, int index) {
        Slot slot = slots.get(index);
        return !slot.hasItem() && slot.mayPlace(stack) && moveItemStackTo(stack, index, index + 1, false);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return target.container != resultSlots && super.canTakeItemForPickAll(carried, target);
    }

    @Override
    public Slot getResultSlot() {
        return slots.get(RESULT);
    }

    @Override
    public List<Slot> getInputGridSlots() {
        return slots.subList(GRID_START, ARMOR_START);
    }

    @Override
    public RecipeBookType getRecipeBookType() {
        return RecipeBookType.CRAFTING;
    }

    @Override
    protected Player owner() {
        return owner;
    }
}
