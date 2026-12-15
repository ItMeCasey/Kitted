package com.itmecasey.kitted.dev;

import com.itmecasey.kitted.api.client.AccessoryRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;

/** A renderer for the client tour: draws a gold nugget, enlarged, on the wearer's back and chest. */
public final class DevRenderer {
    private DevRenderer() {
    }

    static void register() {
        AccessoryRendererRegistry.register(Items.GOLD_NUGGET,
                (stack, slot, index, pose, buffers, light, wearer, model, partialTick) -> {
                    Minecraft minecraft = Minecraft.getInstance();
                    model.body.translateAndRotate(pose);
                    for (float depth : new float[] {0.22F, -0.22F}) {
                        pose.pushPose();
                        pose.translate(0, 0.3F, depth);
                        com.itmecasey.kitted.compat.McCompat.rotateZ(pose, 180);
                        pose.scale(0.7F, 0.7F, 0.7F);
                        minecraft.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light,
                                OverlayTexture.NO_OVERLAY, pose, buffers, minecraft.level, 0);
                        pose.popPose();
                    }
                });
    }
}
