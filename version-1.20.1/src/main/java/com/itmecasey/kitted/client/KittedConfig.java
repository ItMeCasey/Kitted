package com.itmecasey.kitted.client;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;

/** The one client setting, through Barely Core's config so that it looks the same on every loader. */
public final class KittedConfig {
    private KittedConfig() {
    }

    public static void register() {
        var builder = BarelyCoreConfigs.builder("kitted", BarelyCoreConfigs.Side.CLIENT, "kitted-client.toml");
        var emptyClothingShowsArmor = builder.translation("kitted.config.empty_clothing_shows_armor")
                .define("emptyClothingShowsArmor", true);
        builder.register();
        ClientSettings.emptyClothingShowsArmor = () -> {
            try {
                return emptyClothingShowsArmor.get();
            } catch (IllegalStateException notLoadedYet) {
                return true;
            }
        };
    }
}
