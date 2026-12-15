package com.itmecasey.kitted.forge.client;

import com.itmecasey.kitted.client.KittedRenderData;
import com.itmecasey.kitted.forge.ClientEquipment;
import com.itmecasey.kitted.storage.KittedInventory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;

/** Called by the mixin on the player renderer. Kept out of the mixin class so that it can be a normal class. */
public final class ForgeRenderHook {
    private ForgeRenderHook() {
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
