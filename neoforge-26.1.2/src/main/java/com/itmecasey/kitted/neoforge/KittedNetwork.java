package com.itmecasey.kitted.neoforge;

import com.itmecasey.kitted.menu.PopoverState;
import com.itmecasey.kitted.net.PopoverPayload;
import com.itmecasey.kitted.net.SlotsPayload;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.storage.StorageLogic;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Stacks and the visual mode travel with the data attachment's own sync (login, respawn, tracking and
 * {@code syncData}); only the slot list and the toggle request need payloads.
 */
public final class KittedNetwork {
    private KittedNetwork() {
    }

    /** Applies a toggle request, tells scripts which parts changed, and syncs. */
    public static void toggle(ServerPlayer player, VisualTogglePayload payload) {
        StorageLogic.toggle(player, payload, p -> {
            if (p.connection != null) StorageEvents.sync(p);
        });
    }

    static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(PopoverPayload.TYPE, PopoverPayload.CODEC,
                (payload, context) -> PopoverState.set(context.player(), payload.open()));
        registrar.playToClient(SlotsPayload.TYPE, SlotsPayload.CODEC,
                (payload, context) -> SlotRegistry.setClient(payload.slots()));
        registrar.playToServer(VisualTogglePayload.TYPE, VisualTogglePayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) toggle(player, payload);
        });
    }
}
