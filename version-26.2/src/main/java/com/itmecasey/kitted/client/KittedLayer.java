package com.itmecasey.kitted.client;

import java.util.List;

import com.itmecasey.kitted.api.client.AccessoryRendererRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.item.ItemStack;

/** The one layer that draws accessories, and the wings of an elytra that visual mode took off the chest. */
public final class KittedLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final WingsLayer<AvatarRenderState, PlayerModel> wings;

    public KittedLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models,
            EquipmentLayerRenderer equipment) {
        super(parent);
        this.wings = new WingsLayer<>(parent, models, equipment);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, AvatarRenderState state,
            float yRot, float xRot) {
        ItemStack elytra = state.getRenderData(KittedRenderData.WINGS);
        if (elytra != null) {
            ItemStack chest = state.chestEquipment;
            boolean cape = state.showCape;
            state.chestEquipment = elytra;
            // The wings take their texture from the cape, if the player shows one.
            state.showCape = Boolean.TRUE.equals(state.getRenderData(KittedRenderData.CAPE));
            wings.submit(poseStack, collector, lightCoords, state, yRot, xRot);
            state.chestEquipment = chest;
            state.showCape = cape;
        }
        List<KittedRenderData.Worn> worn = state.getRenderData(KittedRenderData.ACCESSORIES);
        if (worn == null || state.isInvisible) return;
        for (KittedRenderData.Worn entry : worn) {
            AccessoryRendererRegistry.get(entry.stack().getItem()).ifPresent(renderer -> {
                poseStack.pushPose();
                renderer.submit(entry.stack(), entry.slotId(), entry.index(), poseStack, collector, lightCoords, state,
                        getParentModel());
                poseStack.popPose();
            });
        }
    }
}
