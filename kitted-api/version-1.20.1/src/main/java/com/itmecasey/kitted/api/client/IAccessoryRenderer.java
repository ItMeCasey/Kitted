package com.itmecasey.kitted.api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Draws one equipped accessory on a player. Client only. */
@FunctionalInterface
public interface IAccessoryRenderer {
    /** The pose stack is at the model root; apply a body part's transform from {@code model} to follow it. */
    void render(ItemStack stack, ResourceLocation slotId, int index, PoseStack poseStack, MultiBufferSource buffers,
            int lightCoords, LivingEntity wearer, HumanoidModel<?> model, float partialTick);
}
