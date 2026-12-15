package com.itmecasey.kitted.forge;

import java.util.UUID;

import com.itmecasey.kitted.storage.KittedInventory;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Server to client: what one player wears. */
public record EquipmentMessage(UUID player, KittedInventory equipment) {
    /** The server encodes with its registries and the client decodes with its own. */
    public static StreamCodec<FriendlyByteBuf, EquipmentMessage> codec(java.util.function.Supplier<RegistryAccess> encodeWith,
            java.util.function.Supplier<RegistryAccess> decodeWith) {
        return StreamCodec.of(
                (buffer, message) -> {
                    buffer.writeUUID(message.player);
                    KittedInventory.STREAM_CODEC.encode(new RegistryFriendlyByteBuf(buffer, encodeWith.get()), message.equipment);
                },
                buffer -> new EquipmentMessage(buffer.readUUID(),
                        KittedInventory.STREAM_CODEC.decode(new RegistryFriendlyByteBuf(buffer, decodeWith.get()))));
    }
}
