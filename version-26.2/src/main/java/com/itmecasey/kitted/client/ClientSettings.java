package com.itmecasey.kitted.client;

/** The player's own settings, filled in by the loader's config. */
public final class ClientSettings {
    public static volatile boolean emptyClothingShowsArmor = true;
    public static volatile boolean replaceInventory = true;

    private ClientSettings() {
    }
}
