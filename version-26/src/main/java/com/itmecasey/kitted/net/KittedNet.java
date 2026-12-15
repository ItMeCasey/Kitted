package com.itmecasey.kitted.net;

import java.util.function.Consumer;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.kitted.menu.PopoverState;
import com.itmecasey.kitted.saved.ClientEquipment;
import com.itmecasey.kitted.saved.EquipmentPayload;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.storage.StorageLogic;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Kitted's messages, registered through Barely Core so every loader sends them the same way. */
public final class KittedNet {
    private KittedNet() {
    }

    /**
     * Registers the messages. Call it while the mod loads, on both sides.
     *
     * @param afterToggle called after a toggle request has been applied, to sync the player
     * @param equipment   whether this loader syncs equipment by message (false where it has an attachment sync)
     */
    public static void register(Consumer<ServerPlayer> afterToggle, boolean equipment) {
        BarelyCorePayloads.protocolVersion("kitted", "1");
        BarelyCorePayloads.playToServer(PopoverPayload.TYPE, PopoverPayload.CODEC,
                (payload, player) -> PopoverState.set(player, payload.open()));
        BarelyCorePayloads.playToServer(VisualTogglePayload.TYPE, VisualTogglePayload.CODEC,
                (payload, player) -> StorageLogic.toggle(player, payload, afterToggle));
        BarelyCorePayloads.playToClient(SlotsPayload.TYPE, SlotsPayload.CODEC,
                (payload, player) -> SlotRegistry.setClient(payload.slots()));
        if (equipment) {
            BarelyCorePayloads.playToClient(EquipmentPayload.TYPE, EquipmentPayload.CODEC,
                    (payload, player) -> ClientEquipment.set(payload.player(), payload.equipment()));
        }
    }

    public static void toServer(CustomPacketPayload payload) {
        BarelyCorePayloads.sendToServer(payload);
    }

    public static void toPlayer(ServerPlayer player, CustomPacketPayload payload) {
        BarelyCorePayloads.sendToPlayer(player, payload);
    }
}
