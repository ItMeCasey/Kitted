package com.itmecasey.kitted.neoforge;

import com.itmecasey.kitted.script.KittedScriptApi;
import com.itmecasey.kitted.script.KubeJsBridge;
import com.itmecasey.kitted.script.ModJsBridge;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.storage.KittedStore;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLPaths;

/** ModJS first, then KubeJS. Both are optional. */
public final class KittedScripting {
    private static final KittedScriptApi.Platform PLATFORM = new KittedScriptApi.Platform() {
        @Override
        public KittedInventory inventory(ServerPlayer player) {
            return KittedStore.of(player);
        }

        @Override
        public void sync(ServerPlayer player) {
            if (player.connection != null) player.syncData(KittedAttachments.INVENTORY);
        }
    };

    /** What KubeJS loads by class name. */
    public static final KittedScriptApi API = new KittedScriptApi("kubejs", PLATFORM);

    private KittedScripting() {
    }

    static void install() {
        ModJsBridge.install(KittedScriptApi.factory(PLATFORM));
        if (KubeJsBridge.present()) KubeJsBridge.writeHelper(FMLPaths.GAMEDIR.get(), KittedScripting.class.getName());
    }
}
