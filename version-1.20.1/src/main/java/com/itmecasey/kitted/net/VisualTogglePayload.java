package com.itmecasey.kitted.net;

import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.VisualModeMask;
import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import net.minecraft.resources.ResourceLocation;

/** Client to server: an eye button (the ordinal of its {@link BodyPart}) or the global button. */
public record VisualTogglePayload(int button) implements BarelyCorePayload {
    public static final int GLOBAL = 4;

    public static final PayloadType<VisualTogglePayload> TYPE = new PayloadType<>(new ResourceLocation("kitted", "visual_toggle"));

    public static final PayloadCodec<VisualTogglePayload> CODEC = PayloadCodec.of(
            (buffer, message) -> buffer.writeVarInt(message.button), buffer -> new VisualTogglePayload(buffer.readVarInt()));

    /** Changes the mask; returns false for a button that does not exist. */
    public boolean apply(KittedInventory inventory) {
        int mask = inventory.visualModeMask();
        if (button == GLOBAL) inventory.setVisualModeMask(VisualModeMask.toggleGlobal(mask));
        else if (button >= 0 && button < BodyPart.values().length) {
            inventory.setVisualModeMask(VisualModeMask.cycle(mask, BodyPart.values()[button]));
        } else return false;
        return true;
    }

    @Override
    public PayloadType<VisualTogglePayload> type() {
        return TYPE;
    }
}
