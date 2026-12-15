package com.itmecasey.kitted.menu;

import com.itmecasey.kitted.api.IAccessoryItem;
import com.itmecasey.kitted.api.KittedTags;
import com.itmecasey.kitted.api.SlotContext;
import com.itmecasey.kitted.plugin.BehaviorRegistry;
import com.itmecasey.kitted.script.ScriptHooks;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** One of the popover's places, added to the inventory menu. It means nothing while its number has no place. */
public final class EquipmentSlotView extends Slot {
    private final Player wearer;
    private final int ordinal;

    EquipmentSlotView(Container container, int ordinal, Player wearer) {
        super(container, ordinal, 0, 0);
        this.wearer = wearer;
        this.ordinal = ordinal;
    }

    public int ordinal() {
        return ordinal;
    }

    /** The place this slot stands for right now, or null if there is none. */
    public EquippedContainer.Place place() {
        var places = KittedSlots.places(wearer.level().isClientSide());
        return ordinal < places.size() ? places.get(ordinal) : null;
    }

    /** Sprite id for the empty place. */
    public String icon() {
        return KittedSlots.icon(place(), wearer.level().isClientSide());
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        EquippedContainer.Place place = place();
        if (place == null || !KittedTags.fits(stack, place.slotId())) return false;
        IAccessoryItem behavior = BehaviorRegistry.get(stack).orElse(null);
        if (behavior != null && !behavior.canEquip(stack, new SlotContext(wearer, place.slotId(), place.index()))) {
            return false;
        }
        // Scripts are the server's: in singleplayer they would otherwise also run for the client's prediction.
        if (wearer.level().isClientSide()) return true;
        return ScriptHooks.fire("can_equip", wearer, place.slotId().toString(), place.index(), stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean mayPickup(Player player) {
        ItemStack stack = getItem();
        if (!stack.isEmpty() && !player.isCreative()
                && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) return false;
        return place() != null && super.mayPickup(player);
    }

    @Override
    public boolean isActive() {
        return !wearer.level().isClientSide() || KittedSlots.client.shows(ordinal);
    }
}
