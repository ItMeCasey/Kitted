package com.itmecasey.kitted.dev;

import com.itmecasey.kitted.api.client.AccessoryRendererRegistry;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;

/** A renderer for the client tour: draws a gold nugget, enlarged, on the wearer's back and chest. */
public final class DevRenderer {
    private DevRenderer() {
    }

    static void register() {
        AccessoryRendererRegistry.register(Items.GOLD_NUGGET,
                (stack, slot, index, pose, collector, light, state, model) -> {
                    Minecraft minecraft = Minecraft.getInstance();
                    ItemStackRenderState item = new ItemStackRenderState();
                    minecraft.getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.FIXED,
                            minecraft.level, null, 0);
                    model.body.translateAndRotate(pose);
                    for (float depth : new float[] {0.22F, -0.22F}) {
                        pose.pushPose();
                        pose.translate(0, 0.3F, depth);
                        pose.mulPose(Axis.ZP.rotationDegrees(180));
                        pose.scale(0.7F, 0.7F, 0.7F);
                        item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
                        pose.popPose();
                    }
                });
    }
}
