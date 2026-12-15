package com.itmecasey.kitted.client;

import java.util.ArrayList;
import java.util.List;

import com.itmecasey.kitted.api.client.AccessoryRendererRegistry;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.storage.KittedStore;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.Shown;
import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Applies the visual mode to what a player's armor and head layers draw: the layers ask the entity for the stack of a
 * slot, and a mixin sends that question here. A worn elytra is not armor, so it is drawn whatever the chest shows.
 */
public final class KittedRenderData {
    public record Worn(ResourceLocation slotId, int index, ItemStack stack) {
    }

    private KittedRenderData() {
    }

    /** The stack the layer should draw for the slot: the armor, the clothing, or nothing. */
    public static ItemStack displayed(LivingEntity entity, EquipmentSlot slot, ItemStack armor) {
        if (!(entity instanceof Player player)) return armor;
        BodyPart part = switch (slot) {
            case HEAD -> BodyPart.HEAD;
            case CHEST -> BodyPart.CHEST;
            case LEGS -> BodyPart.LEGS;
            case FEET -> BodyPart.FEET;
            default -> null;
        };
        if (part == null) return armor;
        KittedInventory inventory = KittedStore.of(player);
        ItemStack clothing = inventory.get(ResourceLocation.parse(part.clothingSlotId()), 0);
        Shown shown = Shown.of(VisualModeMask.get(inventory.visualModeMask(), part), !clothing.isEmpty(),
                ClientSettings.emptyClothingShowsArmor.getAsBoolean());
        return switch (shown) {
            case ARMOR -> armor;
            case CLOTHING -> clothing;
            default -> ItemStack.EMPTY;
        };
    }

    /** The accessories of a player that have a renderer. */
    public static List<Worn> accessories(KittedInventory inventory) {
        List<Worn> worn = new ArrayList<>();
        inventory.forEach((slotId, index, stack) -> {
            if (AccessoryRendererRegistry.get(stack.getItem()).isPresent()) worn.add(new Worn(slotId, index, stack));
        });
        return List.copyOf(worn);
    }
}
