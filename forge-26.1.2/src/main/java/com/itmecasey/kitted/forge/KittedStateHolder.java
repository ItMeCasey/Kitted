package com.itmecasey.kitted.forge;

import com.itmecasey.kitted.client.KittedRenderData;

/** Added to the avatar render state by a mixin: Forge has no place to hang extra data on it. */
public interface KittedStateHolder {
    KittedRenderData.Extras kitted$extras();

    void kitted$extras(KittedRenderData.Extras extras);
}
