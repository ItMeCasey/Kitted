package com.itmecasey.kitted.compat.emi;

import com.itmecasey.kitted.client.popover.Popover;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** EMI: keeps the popover clear of the item list. */
@EmiEntrypoint
public final class KittedEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        registry.addExclusionArea(InventoryScreen.class, (screen, areas) -> Popover.extraAreas()
                .forEach(area -> areas.accept(new Bounds(area.left(), area.top(), area.width(), area.height()))));
    }
}
