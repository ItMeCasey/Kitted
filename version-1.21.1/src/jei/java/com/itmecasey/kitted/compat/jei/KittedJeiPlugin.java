package com.itmecasey.kitted.compat.jei;

import java.util.List;

import com.itmecasey.kitted.client.popover.Popover;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;

/** JEI, and BEI through its JEI bridge: keeps the popover clear of the item list. */
@JeiPlugin
public final class KittedJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath("kitted", "jei");
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(InventoryScreen.class, new IGuiContainerHandler<InventoryScreen>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(InventoryScreen screen) {
                return Popover.extraAreas().stream()
                        .map(area -> new Rect2i(area.left(), area.top(), area.width(), area.height())).toList();
            }
        });
    }
}
