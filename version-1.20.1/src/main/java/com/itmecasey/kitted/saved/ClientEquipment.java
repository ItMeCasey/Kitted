package com.itmecasey.kitted.saved;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.itmecasey.kitted.storage.KittedInventory;

/** The client's copy of the equipment of the players it knows, filled by the server's sync messages. */
public final class ClientEquipment {
    private static final Map<UUID, KittedInventory> PLAYERS = new ConcurrentHashMap<>();

    private ClientEquipment() {
    }

    /** Never null: a player the server has not told about has nothing worn. */
    public static KittedInventory of(UUID player) {
        return PLAYERS.computeIfAbsent(player, id -> new KittedInventory());
    }

    public static KittedInventory existing(UUID player) {
        return PLAYERS.get(player);
    }

    public static void set(UUID player, KittedInventory inventory) {
        PLAYERS.put(player, inventory);
    }

    public static void clear() {
        PLAYERS.clear();
    }
}
