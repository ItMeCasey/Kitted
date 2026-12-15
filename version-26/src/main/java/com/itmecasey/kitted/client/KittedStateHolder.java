package com.itmecasey.kitted.client;


/** Added to the avatar render state by a mixin: nothing else gives it a place for extra data on Forge and Fabric. */
public interface KittedStateHolder {
    KittedRenderData.Extras kitted$extras();

    void kitted$extras(KittedRenderData.Extras extras);
}
