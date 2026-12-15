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

/** A clothing or accessory place in the menu. */
public final class EquipmentSlotView extends Slot {
    private final KittedMenu menu;
    private final Player wearer;
    private final EquippedContainer.Place place;
    /** The slot's sprite id, for the screen to draw while empty. */
    private final String icon;

    EquipmentSlotView(KittedMenu menu, Container container, int slot, Player wearer, EquippedContainer.Place place,
            String icon) {
        super(container, slot, 0, 0);
        this.menu = menu;
        this.wearer = wearer;
        this.place = place;
        this.icon = icon;
    }

    public EquippedContainer.Place place() {
        return place;
    }

    public String icon() {
        return icon;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        if (!KittedTags.fits(stack, place.slotId())) return false;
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
        return super.mayPickup(player);
    }

    @Override
    public boolean isActive() {
        return menu.shows(this);
    }
}
