package com.itmecasey.kitted.client;

import java.util.ArrayList;
import java.util.List;

import com.itmecasey.kitted.api.client.AccessoryRendererRegistry;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.Shown;
import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractSkullBlock;

/**
 * Applies the visual mode to a player's render state. Armor is drawn from the state, not the entity, so swapping the
 * state's stacks reaches the armor layer and every other layer that reads them, without a mixin.
 */
public final class KittedRenderData {
    public record Worn(Identifier slotId, int index, ItemStack stack) {
    }

    /** Accessories that have a renderer. */
    public static final ContextKey<List<Worn>> ACCESSORIES =
            new ContextKey<>(Identifier.fromNamespaceAndPath("kitted", "accessories"));
    /** A worn elytra whose chest place shows something else: its wings are still drawn. */
    public static final ContextKey<ItemStack> WINGS = new ContextKey<>(Identifier.fromNamespaceAndPath("kitted", "wings"));

    /** Whether the player shows a cape, saved while it is switched off beside drawn wings. */
    public static final ContextKey<Boolean> CAPE = new ContextKey<>(Identifier.fromNamespaceAndPath("kitted", "cape"));

    private KittedRenderData() {
    }

    /** Returns the accessories to draw; the caller stores them on the state. */
    public static List<Worn> accessories(KittedInventory inventory) {
        List<Worn> worn = new ArrayList<>();
        inventory.forEach((slotId, index, stack) -> {
            if (AccessoryRendererRegistry.get(stack.getItem()).isPresent()) worn.add(new Worn(slotId, index, stack));
        });
        return List.copyOf(worn);
    }

    /** Swaps the stacks in the state. Returns the elytra whose wings still need drawing, or null. */
    public static ItemStack applyVisualMode(KittedInventory inventory, LivingEntity entity, AvatarRenderState state,
            ItemModelResolver items) {
        int mask = inventory.visualModeMask();
        ItemStack wings = null;
        for (BodyPart part : BodyPart.values()) {
            ItemStack clothing = inventory.get(Identifier.parse(part.clothingSlotId()), 0);
            Shown shown = Shown.of(VisualModeMask.get(mask, part), !clothing.isEmpty(), ClientSettings.emptyClothingShowsArmor);
            if (shown == Shown.ARMOR) continue;
            ItemStack stack = shown == Shown.CLOTHING ? clothing : ItemStack.EMPTY;
            switch (part) {
                case HEAD -> head(entity, state, stack, items);
                case CHEST -> {
                    if (state.chestEquipment.has(DataComponents.GLIDER)) wings = state.chestEquipment;
                    state.chestEquipment = drawable(stack, EquipmentSlot.CHEST);
                }
                case LEGS -> state.legsEquipment = drawable(stack, EquipmentSlot.LEGS);
                case FEET -> state.feetEquipment = drawable(stack, EquipmentSlot.FEET);
            }
        }
        state.setRenderData(CAPE, wings != null && state.showCape);
        if (wings != null) state.showCape = false;
        return wings;
    }

    private static ItemStack drawable(ItemStack stack, EquipmentSlot slot) {
        return HumanoidArmorLayer.shouldRender(stack, slot) ? stack : ItemStack.EMPTY;
    }

    /** A head item is drawn as armor, as a skull or as its item model, the way the vanilla renderer sorts them. */
    private static void head(LivingEntity entity, AvatarRenderState state, ItemStack stack, ItemModelResolver items) {
        state.headEquipment = drawable(stack, EquipmentSlot.HEAD);
        state.headItem.clear();
        state.wornHeadType = null;
        state.wornHeadProfile = null;
        if (stack.getItem() instanceof BlockItem block && block.getBlock() instanceof AbstractSkullBlock skull) {
            state.wornHeadType = skull.getType();
            state.wornHeadProfile = stack.get(DataComponents.PROFILE);
        } else if (!stack.isEmpty() && !HumanoidArmorLayer.shouldRender(stack, EquipmentSlot.HEAD)) {
            items.updateForLiving(state.headItem, stack, ItemDisplayContext.HEAD, entity);
        }
    }
}
