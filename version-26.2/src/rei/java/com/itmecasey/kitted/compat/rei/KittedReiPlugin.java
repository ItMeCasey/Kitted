package com.itmecasey.kitted.compat.rei;

import com.itmecasey.kitted.client.screen.KittedScreen;
import com.itmecasey.kitted.menu.KittedMenu;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.client.registry.transfer.simple.SimpleTransferHandler;
import me.shedaniel.rei.forge.REIPluginClient;
import me.shedaniel.rei.plugin.common.BuiltinPlugin;

/** REI: keeps the tabs clear and lets "+" fill the 2x2 grid. */
@REIPluginClient
public final class KittedReiPlugin implements REIClientPlugin {
    @Override
    public void registerExclusionZones(ExclusionZones zones) {
        zones.register(KittedScreen.class, screen -> screen.extraAreas().stream()
                .map(area -> new Rectangle(area.left(), area.top(), area.width(), area.height())).toList());
    }

    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        registry.register(SimpleTransferHandler.create(KittedMenu.class, BuiltinPlugin.CRAFTING,
                new SimpleTransferHandler.IntRange(KittedMenu.GRID_START, KittedMenu.ARMOR_START)));
    }
}
