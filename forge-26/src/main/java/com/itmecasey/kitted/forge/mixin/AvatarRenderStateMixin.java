package com.itmecasey.kitted.forge.mixin;

import com.itmecasey.kitted.client.KittedRenderData;
import com.itmecasey.kitted.forge.KittedStateHolder;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
abstract class AvatarRenderStateMixin implements KittedStateHolder {
    @Unique
    private KittedRenderData.Extras kitted$extras = KittedRenderData.Extras.NONE;

    @Override
    public KittedRenderData.Extras kitted$extras() {
        return kitted$extras;
    }

    @Override
    public void kitted$extras(KittedRenderData.Extras extras) {
        this.kitted$extras = extras;
    }
}
