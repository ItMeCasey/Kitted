package com.itmecasey.kitted.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.slot.SlotType;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.visual.BodyPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The popover's slots, added behind the 46 of the vanilla inventory menu so that no vanilla slot number changes. The
 * number of them is fixed (the menu is made once per player); what each one stands for follows the slots that exist.
 */
public final class KittedSlots {
    /** Where the vanilla inventory menu ends and ours begin. */
    public static final int START = 46;
    public static final int CLOTHING = BodyPart.values().length;
    /** Accessory places the popover can hold; a slot that does not fit in is left out. */
    public static final int ACCESSORIES = 60;
    public static final int COUNT = CLOTHING + ACCESSORIES;
    public static final String CLOTHING_ICON = "kitted:slot/clothing";

    /** The client says which are on screen. On the server every one counts as active. */
    public interface Visibility {
        boolean shows(int ordinal);
    }

    public static volatile Visibility client = ordinal -> false;

    private static volatile List<EquippedContainer.Place> serverPlaces;
    private static volatile List<EquippedContainer.Place> clientPlaces;

    private KittedSlots() {
    }

    /** Adds the slots to the player's inventory menu. The loader says where a player's equipment is kept. */
    public static void add(AbstractContainerMenu menu, Player owner, Function<Player, KittedInventory> equipment) {
        EquippedContainer container = new EquippedContainer(() -> places(owner.level().isClientSide()),
                () -> equipment.apply(owner));
        for (int i = 0; i < COUNT; i++) menu.addSlot(new EquipmentSlotView(container, i, owner));
    }

    /** Clothing first, then the accessory places in screen order. */
    public static List<EquippedContainer.Place> places(boolean clientSide) {
        List<EquippedContainer.Place> cached = clientSide ? clientPlaces : serverPlaces;
        if (cached != null) return cached;
        List<EquippedContainer.Place> places = compute(clientSide);
        if (clientSide) clientPlaces = places;
        else serverPlaces = places;
        return places;
    }

    /** Works it out again now, for code that must not see an old answer. */
    public static List<EquippedContainer.Place> compute(boolean clientSide) {
        List<EquippedContainer.Place> places = new ArrayList<>();
        for (BodyPart part : BodyPart.values()) places.add(new EquippedContainer.Place(ResourceLocation.parse(part.clothingSlotId()), 0));
        for (SlotType slot : SlotRegistry.visible(clientSide)) {
            for (int index = 0; index < slot.size() && places.size() < COUNT; index++) {
                places.add(new EquippedContainer.Place(ResourceLocation.parse(slot.id()), index));
            }
        }
        return List.copyOf(places);
    }

    /** Call when slots or tags change. */
    public static void invalidate() {
        serverPlaces = null;
        clientPlaces = null;
    }

    public static String icon(EquippedContainer.Place place, boolean clientSide) {
        if (place == null) return "";
        for (BodyPart part : BodyPart.values()) {
            if (part.clothingSlotId().equals(place.slotId().toString())) return CLOTHING_ICON;
        }
        return SlotRegistry.all(clientSide).stream().filter(slot -> slot.id().equals(place.slotId().toString()))
                .map(SlotType::icon).findFirst().orElse("");
    }

    public static boolean isKitted(Slot slot) {
        return slot instanceof EquipmentSlotView;
    }

    /**
     * Shift click, for the inventory menu. Empty means the vanilla rules apply. Our slots go back to the inventory; an
     * inventory slot goes to an empty clothing or accessory place while the popover is open, unless it is armor that
     * has a free armor slot, which stays vanilla.
     */
    public static Optional<ItemStack> quickMove(AbstractContainerMenu menu, Player player, int index) {
        Slot slot = menu.slots.get(index);
        if (!slot.hasItem()) return Optional.empty();
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index >= START) {
            if (!slot.mayPickup(player)) return Optional.of(ItemStack.EMPTY);
            moved = menu.moveItemStackTo(stack, 9, 45, false);
        } else if (index >= 9 && index < 45 && PopoverState.isOpen(player) && !armorFits(menu, player, original)) {
            moved = false;
            for (int i = START; i < START + COUNT && !moved; i++) {
                Slot place = menu.slots.get(i);
                moved = !place.hasItem() && place.mayPlace(stack) && menu.moveItemStackTo(stack, i, i + 1, false);
            }
            if (!moved) return Optional.empty();
        } else {
            return Optional.empty();
        }
        if (!moved) return Optional.of(ItemStack.EMPTY);
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY, original);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return Optional.of(ItemStack.EMPTY);
        slot.onTake(player, stack);
        return Optional.of(original);
    }

    /** Armor that vanilla would wear, because its armor slot is empty. */
    private static boolean armorFits(AbstractContainerMenu menu, Player player, ItemStack stack) {
        EquipmentSlot wanted = player.getEquipmentSlotForItem(stack);
        return wanted.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && !menu.slots.get(8 - wanted.getIndex()).hasItem();
    }
}
