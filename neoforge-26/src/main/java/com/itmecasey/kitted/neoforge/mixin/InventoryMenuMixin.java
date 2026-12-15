package com.itmecasey.kitted.neoforge.mixin;

import java.util.Optional;

import com.itmecasey.kitted.menu.KittedSlots;
import com.itmecasey.kitted.neoforge.KittedAttachments;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the popover's slots behind the vanilla ones, so that no vanilla slot number changes, and keeps them out of two
 * vanilla behaviors: shift click, which must know them, and double click gathering, which must not take from them.
 */
@Mixin(InventoryMenu.class)
abstract class InventoryMenuMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void kitted$addSlots(Inventory inventory, boolean active, Player owner, CallbackInfo info) {
        KittedSlots.add((AbstractContainerMenu) (Object) this, owner, player -> player.getData(KittedAttachments.INVENTORY));
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void kitted$quickMove(Player player, int index, CallbackInfoReturnable<ItemStack> info) {
        Optional<ItemStack> moved = KittedSlots.quickMove((AbstractContainerMenu) (Object) this, player, index);
        moved.ifPresent(info::setReturnValue);
    }

    @Inject(method = "canTakeItemForPickAll", at = @At("HEAD"), cancellable = true)
    private void kitted$pickAll(ItemStack carried, Slot target, CallbackInfoReturnable<Boolean> info) {
        if (KittedSlots.isKitted(target)) info.setReturnValue(false);
    }
}
