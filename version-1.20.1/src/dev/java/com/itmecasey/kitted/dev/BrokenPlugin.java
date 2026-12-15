package com.itmecasey.kitted.dev;

import com.itmecasey.kitted.api.AccessoryRegistration;
import com.itmecasey.kitted.api.IAccessoryPlugin;
import com.itmecasey.kitted.api.SlotDefinition;

/** Fails half way through, on purpose. */
public final class BrokenPlugin implements IAccessoryPlugin {
    @Override
    public String pluginId() {
        return "kitted_broken";
    }

    @Override
    public void register(AccessoryRegistration registration) {
        registration.addSlot(SlotDefinition.of("kitted_broken:half", 1, pluginId()));
        throw new IllegalStateException("broken on purpose (self test)");
    }
}
