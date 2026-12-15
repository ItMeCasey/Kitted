package com.itmecasey.kitted.api.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Draws one equipped accessory on a player. Client only. */
@FunctionalInterface
public interface IAccessoryRenderer {
    /**
     * The pose stack is at the model root; apply a body part's transform from {@code model} to follow it.
     * Rendering works from the render state: there is no entity here.
     */
    void submit(ItemStack stack, Identifier slotId, int index, PoseStack poseStack, SubmitNodeCollector collector,
            int lightCoords, HumanoidRenderState state, HumanoidModel<?> model);
}
