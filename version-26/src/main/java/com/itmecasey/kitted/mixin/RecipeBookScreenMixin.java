package com.itmecasey.kitted.mixin;

import com.itmecasey.kitted.client.popover.Popover;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The popover's slots lie outside the inventory panel, and vanilla throws the item when a click lands outside it.
 * Forge and NeoForge patch that out for clicks on a slot; Fabric runs vanilla, so this does it there. The inventory
 * screen's own check (with the recipe book) is the one that runs, not the container screen's.
 */
@Mixin(AbstractRecipeBookScreen.class)
abstract class RecipeBookScreenMixin {
    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void kitted$popoverSlots(double mouseX, double mouseY, int left, int top, CallbackInfoReturnable<Boolean> info) {
        Popover popover = Popover.current();
        if (popover != null && popover.onSlot(mouseX, mouseY)) info.setReturnValue(false);
    }
}
