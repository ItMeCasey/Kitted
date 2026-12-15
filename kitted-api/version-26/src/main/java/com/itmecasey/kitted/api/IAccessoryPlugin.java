package com.itmecasey.kitted.api;

/**
 * Found with {@link java.util.ServiceLoader}: list your class in
 * {@code META-INF/services/com.itmecasey.kitted.api.IAccessoryPlugin} and give it a public no-argument constructor.
 * A plugin that throws is logged with its class and skipped.
 */
public interface IAccessoryPlugin {
    /** Your mod id: the source of your slot definitions and the name in log messages. */
    String pluginId();

    /** Called once on both sides, after items are registered. */
    void register(AccessoryRegistration registration);

    /**
     * Called once on the client only. Register renderers here, and keep client classes inside this method body so a
     * dedicated server never loads them.
     */
    default void registerClient() {
    }
}
