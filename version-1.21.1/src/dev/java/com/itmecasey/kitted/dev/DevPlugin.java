package com.itmecasey.kitted.dev;

import java.util.List;

import com.itmecasey.kitted.api.AccessoryModifier;
import com.itmecasey.kitted.api.AccessoryRegistration;
import com.itmecasey.kitted.api.IAccessoryItem;
import com.itmecasey.kitted.api.IAccessoryPlugin;
import com.itmecasey.kitted.api.SlotContext;
import com.itmecasey.kitted.api.SlotDefinition;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A working plugin for the self test. */
public final class DevPlugin implements IAccessoryPlugin {
    public static int equipped;
    public static int unequipped;
    public static int ticked;

    /** Counts its events and gives 4 health. */
    static final IAccessoryItem STICK = new IAccessoryItem() {
        @Override
        public void onEquip(ItemStack stack, SlotContext context) {
            equipped++;
        }

        @Override
        public void onUnequip(ItemStack stack, SlotContext context) {
            unequipped++;
        }

        @Override
        public void accessoryTick(ItemStack stack, SlotContext context) {
            ticked++;
        }

        @Override
        public List<AccessoryModifier> getAttributeModifiers(ItemStack stack, SlotContext context) {
            return List.of(new AccessoryModifier(Attributes.MAX_HEALTH, "health", 4, AttributeModifier.Operation.ADD_VALUE));
        }
    };

    @Override
    public String pluginId() {
        return "kitted_dev";
    }

    @Override
    public void registerClient() {
        DevRenderer.register();
    }

    @Override
    public void register(AccessoryRegistration registration) {
        registration.addSlot(SlotDefinition.of("kitted_dev:trinket", 1, pluginId()));
        registration.registerBehavior(Items.STICK, STICK);
    }
}
