package com.itmecasey.kitted.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client to server: open the Kitted inventory. */
public record OpenPayload() implements CustomPacketPayload {
    public static final Type<OpenPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("kitted", "open"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenPayload> CODEC = StreamCodec.unit(new OpenPayload());

    @Override
    public Type<OpenPayload> type() {
        return TYPE;
    }
}
