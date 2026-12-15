package com.itmecasey.kitted.net;

import java.util.List;

import com.itmecasey.kitted.slot.SlotType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: the merged accessory slots, on login and datapack reload. */
public record SlotsPayload(List<SlotType> slots) implements CustomPacketPayload {
    public static final Type<SlotsPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("kitted", "slots"));

    private static final StreamCodec<io.netty.buffer.ByteBuf, SlotType> SLOT = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SlotType::id,
            ByteBufCodecs.VAR_INT, SlotType::size,
            ByteBufCodecs.STRING_UTF8, SlotType::icon,
            ByteBufCodecs.VAR_INT, SlotType::priority,
            SlotType::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, SlotsPayload> CODEC =
            SLOT.apply(ByteBufCodecs.list()).map(SlotsPayload::new, SlotsPayload::slots).cast();

    @Override
    public Type<SlotsPayload> type() {
        return TYPE;
    }
}
