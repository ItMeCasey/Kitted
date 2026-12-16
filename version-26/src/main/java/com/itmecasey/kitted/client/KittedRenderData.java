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

    /**
     * What Kitted adds to a player's render state: the accessories that have a renderer, a worn elytra whose chest place
     * shows something else (its wings are still drawn), and whether the player showed a cape before it was switched off
     * beside the wings.
     */
    public record Extras(List<Worn> accessories, ItemStack wings, boolean cape) {
        public static final Extras NONE = new Extras(List.of(), null, false);
    }

    /** How the loader attaches {@link Extras} to a render state. */
    public interface Access {
        void set(AvatarRenderState state, Extras extras);

        Extras get(AvatarRenderState state);
    }

    public static volatile Access access;

    private KittedRenderData() {
    }

    /** Called after the game fills a player's render state: stores the extras and applies the visual mode. */
    public static void extract(KittedInventory inventory, LivingEntity entity, AvatarRenderState state,
            ItemModelResolver items) {
        boolean showedCape = state.showCape;
        ItemStack wings = applyVisualMode(inventory, entity, state, items);
        access.set(state, new Extras(accessories(inventory), wings, wings != null && showedCape));
    }

    /** For a player with no equipment (or no data yet). */
    public static void clear(AvatarRenderState state) {
        access.set(state, Extras.NONE);
    }

    private static List<Worn> accessories(KittedInventory inventory) {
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
            Shown shown = Shown.of(VisualModeMask.get(mask, part), !clothing.isEmpty(), ClientSettings.emptyClothingShowsArmor.getAsBoolean());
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
