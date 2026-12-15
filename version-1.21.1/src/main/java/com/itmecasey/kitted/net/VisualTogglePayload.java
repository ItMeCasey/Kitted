package com.itmecasey.kitted.net;

import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: an eye button (the ordinal of its {@link BodyPart}) or the global button. */
public record VisualTogglePayload(int button) implements CustomPacketPayload {
    public static final int GLOBAL = 4;

    public static final Type<VisualTogglePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("kitted", "visual_toggle"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VisualTogglePayload> CODEC =
            ByteBufCodecs.VAR_INT.map(VisualTogglePayload::new, VisualTogglePayload::button).cast();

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
    public Type<VisualTogglePayload> type() {
        return TYPE;
    }
}
