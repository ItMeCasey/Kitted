package com.itmecasey.kitted.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;

/** The few Minecraft calls that differ between Minecraft versions. One copy per version family. */
public final class McCompat {
    private McCompat() {
    }

    /** Throws a stack out of the player's hands, as a drop of a stack that is not from the hand. */
    public static void drop(ServerPlayer player, ItemStack stack) {
        player.drop(stack, false);
    }

    /** Turns the pose around the Z axis (a flip of the player model in the dev tools). */
    public static void rotateZ(PoseStack pose, float degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    public static boolean keepInventory(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
    }

    public static void setKeepInventory(MinecraftServer server, boolean value) {
        server.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(value, server);
    }

    /** The pack.mcmeta of a datapack the dev tools write: its format number is the version's. */
    public static String packMeta(String description) {
        return "{\"pack\":{\"description\":\"" + description + "\",\"pack_format\":48}}";
    }
}
