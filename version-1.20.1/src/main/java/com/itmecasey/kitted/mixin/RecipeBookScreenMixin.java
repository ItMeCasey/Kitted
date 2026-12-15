package com.itmecasey.kitted.mixin;

import com.itmecasey.kitted.client.popover.Popover;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The popover's slots lie outside the inventory panel, and vanilla throws the item when a click lands outside it.
 * Forge and NeoForge patch that out for clicks on a slot; Fabric runs vanilla, so this does it there. The inventory
 * screen's own check (with the recipe book) is the one that runs.
 */
@Mixin(InventoryScreen.class)
abstract class RecipeBookScreenMixin {
    /** The popover's panel is part of the screen's background: after the inventory's texture, before the slots. */
    @Inject(method = "renderBg", at = @At("TAIL"))
    private void kitted$panel(GuiGraphics graphics, float partialTick, int mouseX, int mouseY, CallbackInfo info) {
        Popover popover = Popover.current();
        if (popover != null) popover.extractBackground(graphics);
    }

    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void kitted$popoverSlots(double mouseX, double mouseY, int left, int top, int button,
            CallbackInfoReturnable<Boolean> info) {
        Popover popover = Popover.current();
        if (popover != null && popover.onSlot(mouseX, mouseY)) info.setReturnValue(false);
    }
}
