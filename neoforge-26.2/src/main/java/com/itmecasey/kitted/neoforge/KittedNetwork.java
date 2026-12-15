package com.itmecasey.kitted.neoforge;

import com.itmecasey.kitted.net.SlotsPayload;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.slot.SlotRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Stacks and the visual mode travel with the data attachment's own sync (login, respawn, tracking and
 * {@code syncData}); only the slot list and the toggle request need payloads.
 */
final class KittedNetwork {
    private KittedNetwork() {
    }

    static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(SlotsPayload.TYPE, SlotsPayload.CODEC,
                (payload, context) -> SlotRegistry.setClient(payload.slots()));
        registrar.playToServer(VisualTogglePayload.TYPE, VisualTogglePayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player
                    && payload.apply(player.getData(KittedAttachments.INVENTORY))) {
                player.syncData(KittedAttachments.INVENTORY);
            }
        });
    }
}
