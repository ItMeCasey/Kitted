package com.itmecasey.kitted.forge.mixin;

import com.itmecasey.kitted.forge.client.ForgeRenderHook;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After the game fills a player's render state: apply the visual mode and add the accessories. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("RETURN"))
    private void kitted$extract(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo info) {
        ForgeRenderHook.extract(avatar, state);
    }
}
