package com.itmecasey.kitted.slot;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.itmecasey.kitted.api.SlotDefinition;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loads {@code data/<namespace>/accessory_slots/<name>.json}. Every pack's copy of a file is read, not only the top one,
 * so that mods and datapacks add to a slot instead of replacing it.
 */
public class SlotReloader extends SimplePreparableReloadListener<List<SlotDefinition>> {
    private static final Logger LOGGER = LoggerFactory.getLogger("Kitted");
    private static final FileToIdConverter FILES = FileToIdConverter.json("accessory_slots");

    @Override
    protected List<SlotDefinition> prepare(ResourceManager manager, ProfilerFiller profiler) {
        List<SlotDefinition> definitions = new ArrayList<>();
        FILES.listMatchingResourceStacks(manager).forEach((file, stack) -> {
            ResourceLocation id = FILES.fileToId(file);
            for (Resource resource : stack) {
                try (Reader reader = resource.openAsReader()) {
                    definitions.add(SlotJson.parse(JsonParser.parseReader(reader), id.toString(), resource.sourcePackId()));
                } catch (IOException | JsonParseException | IllegalArgumentException e) {
                    LOGGER.error("Skipping slot file {} from pack {}: {}", file, resource.sourcePackId(), e.getMessage());
                }
            }
        });
        return definitions;
    }

    @Override
    protected void apply(List<SlotDefinition> definitions, ResourceManager manager, ProfilerFiller profiler) {
        SlotRegistry.load(definitions);
    }
}
