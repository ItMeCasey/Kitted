package com.itmecasey.kitted.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: the popover was opened or closed, so that shift click knows where items go. */
public record PopoverPayload(boolean open) implements CustomPacketPayload {
    public static final Type<PopoverPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("kitted", "popover"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PopoverPayload> CODEC =
            ByteBufCodecs.BOOL.map(PopoverPayload::new, PopoverPayload::open).cast();

    @Override
    public Type<PopoverPayload> type() {
        return TYPE;
    }
}
