package com.itmecasey.kitted.plugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;

import com.itmecasey.kitted.api.AccessoryRegistration;
import com.itmecasey.kitted.api.IAccessoryItem;
import com.itmecasey.kitted.api.IAccessoryPlugin;
import com.itmecasey.kitted.api.SlotDefinition;
import com.itmecasey.kitted.slot.SlotRegistry;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Finds and starts the plugins. A plugin that fails is logged and skipped, and nothing it had registered so far is kept.
 */
public final class PluginLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger("Kitted");

    private record Loaded(String id, IAccessoryPlugin plugin) {
    }

    private static List<Loaded> plugins = List.of();

    private PluginLoader() {
    }

    /** Both sides, once, after items are registered. */
    public static void load() {
        List<Loaded> found = discover();
        List<Loaded> working = new ArrayList<>();
        List<SlotDefinition> slots = new ArrayList<>();
        for (Loaded loaded : found) {
            Buffer buffer = new Buffer();
            try {
                loaded.plugin().register(buffer);
            } catch (Exception | LinkageError e) {
                LOGGER.error("Plugin {} ({}) failed to register", loaded.id(), loaded.plugin().getClass().getName(), e);
                continue;
            }
            slots.addAll(buffer.slots);
            buffer.behaviors.forEach(Runnable::run);
            working.add(loaded);
        }
        plugins = List.copyOf(working);
        SlotRegistry.setPluginDefinitions(slots);
        LOGGER.info("Loaded {} of {} accessory plugins", working.size(), found.size());
    }

    /** Client only, after {@link #load}. */
    public static void loadClient() {
        for (Loaded loaded : plugins) {
            try {
                loaded.plugin().registerClient();
            } catch (Exception | LinkageError e) {
                LOGGER.error("Plugin {} ({}) failed to register its client parts", loaded.id(),
                        loaded.plugin().getClass().getName(), e);
            }
        }
    }

    /** Sorted by plugin id, so that the order, and who wins a double registration, is the same every start. */
    private static List<Loaded> discover() {
        List<Loaded> found = new ArrayList<>();
        Iterator<ServiceLoader.Provider<IAccessoryPlugin>> providers = ServiceLoader
                .load(IAccessoryPlugin.class, IAccessoryPlugin.class.getClassLoader()).stream().iterator();
        while (true) {
            String name = "unknown";
            try {
                if (!providers.hasNext()) break;
                ServiceLoader.Provider<IAccessoryPlugin> provider = providers.next();
                name = provider.type().getName();
                IAccessoryPlugin plugin = provider.get();
                found.add(new Loaded(plugin.pluginId(), plugin));
            } catch (ServiceConfigurationError | Exception | LinkageError e) {
                LOGGER.error("Could not load accessory plugin {}", name, e);
            }
        }
        found.sort(Comparator.comparing(Loaded::id).thenComparing(loaded -> loaded.plugin().getClass().getName()));
        return found;
    }

    private static final class Buffer implements AccessoryRegistration {
        private final List<SlotDefinition> slots = new ArrayList<>();
        private final List<Runnable> behaviors = new ArrayList<>();

        @Override
        public void addSlot(SlotDefinition definition) {
            slots.add(definition);
        }

        @Override
        public void registerBehavior(Item item, IAccessoryItem behavior) {
            behaviors.add(() -> {
                if (!BehaviorRegistry.register(item, behavior)) LOGGER.warn("{} already has a behavior", item);
            });
        }

        @Override
        public void registerBehavior(TagKey<Item> tag, IAccessoryItem behavior) {
            behaviors.add(() -> {
                if (!BehaviorRegistry.register(tag, behavior)) LOGGER.warn("{} already has a behavior", tag.location());
            });
        }
    }
}
