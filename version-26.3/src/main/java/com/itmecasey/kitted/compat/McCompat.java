package com.itmecasey.kitted.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Prediction;
import org.joml.Matrix4f;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The few Minecraft calls that differ between the 26.x versions. One copy per version, in version-26.3. */
public final class McCompat {
    private McCompat() {
    }

    /** Throws a stack out of the player's hands, as a drop of a stack that is not from the hand. */
    public static void drop(ServerPlayer player, ItemStack stack) {
        player.drop(stack, false, Prediction.PREDICTED);
    }

    /** Turns the pose around the Z axis (a flip of the player model in the dev tools). */
    public static void rotateZ(PoseStack pose, float degrees) {
        pose.mulPose(new Matrix4f().rotateZ((float) Math.toRadians(degrees)));
    }
}
