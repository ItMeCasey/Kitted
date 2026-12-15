package com.itmecasey.kitted.slot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.itmecasey.kitted.api.KittedTags;
import com.itmecasey.kitted.api.SlotDefinition;
import com.itmecasey.kitted.menu.KittedSlots;
import com.itmecasey.kitted.visual.BodyPart;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The server's merged accessory slots: datapack, plugin and script definitions. */
public final class SlotRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger("Kitted");
    private static final Set<String> CLOTHING = Arrays.stream(BodyPart.values())
            .map(BodyPart::clothingSlotId).collect(Collectors.toUnmodifiableSet());

    private static volatile List<SlotDefinition> pluginDefinitions = List.of();
    private static volatile List<SlotDefinition> scriptDefinitions = List.of();
    private static volatile List<SlotDefinition> datapackDefinitions = List.of();
    private static volatile List<SlotType> slots = List.of();
    private static volatile List<SlotType> clientSlots = List.of();

    private SlotRegistry() {
    }

    public static void setPluginDefinitions(Collection<SlotDefinition> definitions) {
        pluginDefinitions = List.copyOf(definitions);
    }

    public static void setScriptDefinitions(Collection<SlotDefinition> definitions) {
        scriptDefinitions = List.copyOf(definitions);
        merge();
    }

    /** Called on each datapack load. */
    public static void load(Collection<SlotDefinition> definitions) {
        datapackDefinitions = List.copyOf(definitions);
        merge();
        LOGGER.info("Loaded {} accessory slots", slots.size());
    }

    private static synchronized void merge() {
        List<SlotDefinition> all = new ArrayList<>(datapackDefinitions);
        all.addAll(pluginDefinitions);
        all.addAll(scriptDefinitions);
        all.removeIf(definition -> {
            boolean reserved = CLOTHING.contains(definition.id());
            if (reserved) LOGGER.warn("{} defines {}, which is a clothing slot; ignored", definition.source(), definition.id());
            return reserved;
        });
        slots = SlotMerger.merge(all);
        KittedSlots.invalidate();
    }

    public static List<SlotType> all() {
        return slots;
    }

    /** What the server sent this client. Kept apart from the server's own list, which shares the process in singleplayer. */
    public static void setClient(List<SlotType> synced) {
        clientSlots = List.copyOf(synced);
        KittedSlots.invalidate();
    }

    public static List<SlotType> all(boolean clientSide) {
        return clientSide ? clientSlots : slots;
    }

    /** The slots the server shows: with room, and with at least one item in their tag. Call after tags are loaded. */
    public static List<SlotType> visible() {
        return visible(false);
    }

    /**
     * The slots on screen. The server works them out from its tags and caps them at what the popover can hold; the client
     * shows exactly what the server sent.
     */
    public static List<SlotType> visible(boolean clientSide) {
        if (clientSide) return clientSlots;
        List<SlotType> shown = new ArrayList<>();
        int places = 0;
        for (SlotType slot : slots) {
            boolean tagged = BuiltInRegistries.ITEM.getTagOrEmpty(KittedTags.slot(ResourceLocation.parse(slot.id()))).iterator().hasNext();
            if (slot.size() <= 0 || !tagged) continue;
            if (places + slot.size() > KittedSlots.ACCESSORIES) {
                LOGGER.warn("Accessory slot {} does not fit in the popover ({} places at most) and is left out", slot.id(),
                        KittedSlots.ACCESSORIES);
                continue;
            }
            places += slot.size();
            shown.add(slot);
        }
        return List.copyOf(shown);
    }
}
