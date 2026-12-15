package com.itmecasey.kitted.net;

import java.util.ArrayList;
import java.util.List;

import com.itmecasey.kitted.slot.SlotType;
import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import net.minecraft.resources.ResourceLocation;

/** Server to client: the merged accessory slots, on login and datapack reload. */
public record SlotsPayload(List<SlotType> slots) implements BarelyCorePayload {
    public static final PayloadType<SlotsPayload> TYPE = new PayloadType<>(new ResourceLocation("kitted", "slots"));
    public static final PayloadCodec<SlotsPayload> CODEC = PayloadCodec.of((buffer, message) -> {
        buffer.writeVarInt(message.slots.size());
        for (SlotType slot : message.slots) {
            buffer.writeUtf(slot.id());
            buffer.writeVarInt(slot.size());
            buffer.writeUtf(slot.icon());
            buffer.writeVarInt(slot.priority());
        }
    }, buffer -> {
        List<SlotType> slots = new ArrayList<>();
        for (int left = buffer.readVarInt(); left > 0; left--) {
            slots.add(new SlotType(buffer.readUtf(), buffer.readVarInt(), buffer.readUtf(), buffer.readVarInt()));
        }
        return new SlotsPayload(slots);
    });

    @Override
    public PayloadType<SlotsPayload> type() {
        return TYPE;
    }
}
