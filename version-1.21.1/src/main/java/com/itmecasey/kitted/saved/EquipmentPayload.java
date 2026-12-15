package com.itmecasey.kitted.saved;

import java.util.UUID;

import com.itmecasey.kitted.storage.KittedInventory;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: what one player wears. Loaders with their own attachment sync (NeoForge) do not use it. */
public record EquipmentPayload(UUID player, KittedInventory equipment) implements CustomPacketPayload {
    public static final Type<EquipmentPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("kitted", "equipment"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EquipmentPayload> CODEC = StreamCodec.of(
            (buffer, message) -> {
                buffer.writeUUID(message.player);
                KittedInventory.STREAM_CODEC.encode(buffer, message.equipment);
            },
            buffer -> new EquipmentPayload(buffer.readUUID(), KittedInventory.STREAM_CODEC.decode(buffer)));

    @Override
    public Type<EquipmentPayload> type() {
        return TYPE;
    }
}
