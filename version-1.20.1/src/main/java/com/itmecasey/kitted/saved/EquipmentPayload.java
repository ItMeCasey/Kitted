package com.itmecasey.kitted.saved;

import java.util.UUID;

import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.kitted.storage.KittedInventory;
import net.minecraft.resources.ResourceLocation;

/** Server to client: what one player wears. */
public record EquipmentPayload(UUID player, KittedInventory equipment) implements BarelyCorePayload {
    public static final PayloadType<EquipmentPayload> TYPE = new PayloadType<>(new ResourceLocation("kitted", "equipment"));
    public static final PayloadCodec<EquipmentPayload> CODEC = PayloadCodec.of(
            (buffer, message) -> {
                buffer.writeUUID(message.player);
                KittedInventory.STREAM_CODEC.encode(buffer, message.equipment);
            },
            buffer -> new EquipmentPayload(buffer.readUUID(), KittedInventory.STREAM_CODEC.decode(buffer)));

    @Override
    public PayloadType<EquipmentPayload> type() {
        return TYPE;
    }
}
