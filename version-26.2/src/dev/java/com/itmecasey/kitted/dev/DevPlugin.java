package com.itmecasey.kitted.dev;

import com.itmecasey.kitted.api.AccessoryRegistration;
import com.itmecasey.kitted.api.IAccessoryItem;
import com.itmecasey.kitted.api.IAccessoryPlugin;
import com.itmecasey.kitted.api.SlotDefinition;
import net.minecraft.world.item.Items;

/** A working plugin for the self test. */
public final class DevPlugin implements IAccessoryPlugin {
    static final IAccessoryItem STICK = new IAccessoryItem() {
    };

    @Override
    public String pluginId() {
        return "kitted_dev";
    }

    @Override
    public void register(AccessoryRegistration registration) {
        registration.addSlot(SlotDefinition.of("kitted_dev:trinket", 1, pluginId()));
        registration.registerBehavior(Items.STICK, STICK);
    }
}
