package com.itmecasey.kitted.compat.rei;

import com.itmecasey.kitted.client.popover.Popover;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** REI: keeps the popover clear of the item list. */
public final class KittedReiPlugin implements REIClientPlugin {
    @Override
    public void registerExclusionZones(ExclusionZones zones) {
        zones.register(InventoryScreen.class, screen -> Popover.extraAreas().stream()
                .map(area -> new Rectangle(area.left(), area.top(), area.width(), area.height())).toList());
    }
}
