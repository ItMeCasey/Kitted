package com.itmecasey.kitted.mixin;

import com.itmecasey.kitted.client.KittedRenderData;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The layer asks the entity what is in a slot; the visual mode answers instead (armor, clothing or nothing). */
@Mixin(HumanoidArmorLayer.class)
abstract class HumanoidArmorLayerMixin {
    // NeoForge overloads the method, so every one of that name is searched.
    @Redirect(method = "renderArmorPiece*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack kitted$shown(LivingEntity entity, EquipmentSlot slot) {
        return KittedRenderData.displayed(entity, slot, entity.getItemBySlot(slot));
    }
}
