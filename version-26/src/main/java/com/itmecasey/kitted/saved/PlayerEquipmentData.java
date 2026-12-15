package com.itmecasey.kitted.saved;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.itmecasey.kitted.storage.KittedInventory;
import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * Every player's equipment, in the overworld's saved-data store, so that it saves, backs up and copies with the world.
 * Forge and Fabric (no attachment sync of our own) keep it here; a player's UUID does not change on respawn or in another dimension, so there is nothing
 * to copy. A player's entry is read when it is first asked for, so that a mod missing from the pack costs that player's
 * items and nobody else's.
 */
public final class PlayerEquipmentData extends SavedData {
    public static final Codec<PlayerEquipmentData> CODEC =
            Codec.unboundedMap(Codec.STRING, CompoundTag.CODEC).xmap(PlayerEquipmentData::new, PlayerEquipmentData::encode);

    public static final SavedDataType<PlayerEquipmentData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("kitted", "equipment"), PlayerEquipmentData::new, CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Map<String, CompoundTag> saved = new HashMap<>();
    private final Map<UUID, KittedInventory> live = new HashMap<>();
    private HolderLookup.Provider registries;

    public PlayerEquipmentData() {
    }

    private PlayerEquipmentData(Map<String, CompoundTag> saved) {
        this.saved.putAll(saved);
    }

    public static PlayerEquipmentData of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public KittedInventory get(UUID player, HolderLookup.Provider registries) {
        this.registries = registries;
        // Asked for on the server's tick or a menu click: the file is written at the next save.
        setDirty();
        return live.computeIfAbsent(player, id -> {
            KittedInventory inventory = new KittedInventory();
            CompoundTag tag = saved.get(id.toString());
            if (tag != null) inventory.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
            return inventory;
        });
    }

    private Map<String, CompoundTag> encode() {
        Map<String, CompoundTag> out = new HashMap<>(saved);
        if (registries == null) return out;
        live.forEach((id, inventory) -> {
            if (inventory.isDefault() && inventory.health() == 0) {
                out.remove(id.toString());
                return;
            }
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
            inventory.save(output);
            out.put(id.toString(), output.buildResult());
        });
        return out;
    }
}
