package com.itmecasey.kitted.client;

import java.util.function.BooleanSupplier;

/** The client's settings, as the rendering reads them. */
public final class ClientSettings {
    /** Asked each time: on Forge and NeoForge the config is loaded after the mod is constructed. */
    public static volatile BooleanSupplier emptyClothingShowsArmor = () -> true;

    private ClientSettings() {
    }
}
