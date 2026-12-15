package com.itmecasey.kitted.net;


import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import net.minecraft.resources.ResourceLocation;

/** Client to server: the popover was opened or closed, so that shift click knows where items go. */
public record PopoverPayload(boolean open) implements BarelyCorePayload {
    public static final PayloadType<PopoverPayload> TYPE = new PayloadType<>(new ResourceLocation("kitted", "popover"));
    public static final PayloadCodec<PopoverPayload> CODEC = PayloadCodec.of(
            (buffer, message) -> buffer.writeBoolean(message.open), buffer -> new PopoverPayload(buffer.readBoolean()));

    @Override
    public PayloadType<PopoverPayload> type() {
        return TYPE;
    }
}
