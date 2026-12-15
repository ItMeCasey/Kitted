package com.itmecasey.kitted.client;

import com.itmecasey.kitted.api.client.AccessoryRendererRegistry;
import com.itmecasey.kitted.storage.KittedStore;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** The one layer that draws accessories. */
public final class KittedLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public KittedLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        for (KittedRenderData.Worn entry : KittedRenderData.accessories(KittedStore.of(player))) {
            AccessoryRendererRegistry.get(entry.stack().getItem()).ifPresent(renderer -> {
                poseStack.pushPose();
                renderer.render(entry.stack(), entry.slotId(), entry.index(), poseStack, buffers, light, player,
                        getParentModel(), partialTick);
                poseStack.popPose();
            });
        }
    }
}
