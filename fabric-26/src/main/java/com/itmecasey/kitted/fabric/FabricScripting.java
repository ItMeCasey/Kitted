package com.itmecasey.kitted.fabric;

import com.itmecasey.kitted.saved.EquipmentSync;
import com.itmecasey.kitted.script.KittedScriptApi;
import com.itmecasey.kitted.script.KubeJsBridge;
import com.itmecasey.kitted.script.ModJsBridge;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.storage.KittedStore;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

/** ModJS first, then KubeJS. Both are optional. */
public final class FabricScripting {
    private static final KittedScriptApi.Platform PLATFORM = new KittedScriptApi.Platform() {
        @Override
        public KittedInventory inventory(ServerPlayer player) {
            return KittedStore.of(player);
        }

        @Override
        public void sync(ServerPlayer player) {
            EquipmentSync.send(player);
        }
    };

    /** What KubeJS loads by class name. */
    public static final KittedScriptApi API = new KittedScriptApi("kubejs", PLATFORM);

    private FabricScripting() {
    }

    static void install() {
        ModJsBridge.install(KittedScriptApi.factory(PLATFORM));
        if (KubeJsBridge.present()) KubeJsBridge.writeHelper(FabricLoader.getInstance().getGameDir(), FabricScripting.class.getName());
    }
}
