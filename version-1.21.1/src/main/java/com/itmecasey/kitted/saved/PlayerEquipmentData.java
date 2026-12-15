package com.itmecasey.kitted.saved;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.itmecasey.kitted.storage.KittedInventory;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Every player's equipment, in the overworld's saved-data store, so that it saves, backs up and copies with the world.
 * Forge and Fabric (no attachment sync of our own) keep it here; a player's UUID does not change on respawn or in
 * another dimension, so there is nothing to copy. A player's entry is read when it is first asked for, so that a mod
 * missing from the pack costs that player's items and nobody else's.
 */
public final class PlayerEquipmentData extends SavedData {
    public static final String NAME = "kitted_equipment";

    private final Map<String, CompoundTag> saved = new HashMap<>();
    private final Map<UUID, KittedInventory> live = new HashMap<>();
    private HolderLookup.Provider registries;

    public PlayerEquipmentData() {
    }

    public static PlayerEquipmentData load(CompoundTag tag, HolderLookup.Provider registries) {
        PlayerEquipmentData data = new PlayerEquipmentData();
        for (String key : tag.getAllKeys()) data.saved.put(key, tag.getCompound(key));
        return data;
    }

    public static SavedData.Factory<PlayerEquipmentData> factory() {
        return new SavedData.Factory<>(PlayerEquipmentData::new, PlayerEquipmentData::load, null);
    }

    public static PlayerEquipmentData of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(factory(), NAME);
    }

    public KittedInventory get(UUID player, HolderLookup.Provider registries) {
        this.registries = registries;
        // Asked for on the server's tick or a menu click: the file is written at the next save.
        setDirty();
        return live.computeIfAbsent(player, id -> {
            KittedInventory inventory = new KittedInventory();
            CompoundTag tag = saved.get(id.toString());
            if (tag != null) inventory.load(tag, registries);
            return inventory;
        });
    }

    @Override
    public CompoundTag save(CompoundTag out, HolderLookup.Provider registries) {
        Map<String, CompoundTag> all = new HashMap<>(saved);
        HolderLookup.Provider use = this.registries != null ? this.registries : registries;
        live.forEach((id, inventory) -> {
            if (inventory.isDefault() && inventory.health() == 0) {
                all.remove(id.toString());
                return;
            }
            CompoundTag tag = new CompoundTag();
            inventory.save(tag, use);
            all.put(id.toString(), tag);
        });
        all.forEach(out::put);
        return out;
    }
}
