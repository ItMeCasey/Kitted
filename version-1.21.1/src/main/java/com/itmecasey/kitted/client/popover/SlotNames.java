package com.itmecasey.kitted.client.popover;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A slot's name: the lang key {@code kitted.slot.<namespace>.<name>}, else the id's name spelled out. */
public final class SlotNames {
    private SlotNames() {
    }

    public static Component of(ResourceLocation slotId) {
        return Component.translatableWithFallback("kitted.slot." + slotId.getNamespace() + "." + slotId.getPath(),
                spelled(slotId.getPath()));
    }

    static String spelled(String path) {
        StringBuilder name = new StringBuilder();
        for (String word : path.split("_")) {
            if (word.isEmpty()) continue;
            if (!name.isEmpty()) name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }
}
