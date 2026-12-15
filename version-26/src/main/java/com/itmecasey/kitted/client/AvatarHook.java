package com.itmecasey.kitted.client;

import com.itmecasey.kitted.saved.ClientEquipment;
import com.itmecasey.kitted.storage.KittedInventory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;

/** Called by the mixin on the player renderer. Kept out of the mixin class so that it can be a normal class. */
public final class AvatarHook {
    private AvatarHook() {
    }

    public static void extract(Avatar avatar, AvatarRenderState state) {
        KittedInventory inventory = avatar instanceof Player player ? ClientEquipment.existing(player.getUUID()) : null;
        if (inventory == null) {
            KittedRenderData.clear(state);
            return;
        }
        KittedRenderData.extract(inventory, avatar, state, Minecraft.getInstance().getItemModelResolver());
    }
}
