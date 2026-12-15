package com.itmecasey.kitted.neoforge;

import java.util.function.Supplier;

import com.itmecasey.kitted.menu.KittedMenu;
import com.itmecasey.kitted.net.SlotsPayload;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.slot.SlotType;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class KittedMenus {
    static final DeferredRegister<MenuType<?>> TYPES = DeferredRegister.create(Registries.MENU, KittedNeoForge.ID);

    public static final Supplier<MenuType<KittedMenu>> INVENTORY = TYPES.register("inventory",
            () -> IMenuTypeExtension.create((containerId, inventory, buffer) -> new KittedMenu(KittedMenus.INVENTORY.get(),
                    containerId, inventory, SlotsPayload.CODEC.decode(buffer).slots(),
                    () -> inventory.player.getData(KittedAttachments.INVENTORY))));

    private KittedMenus() {
    }

    /** Server side. The slot list goes along, so that both sides build the same slots. */
    public static void open(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return;
        List<SlotType> slots = SlotRegistry.visible();
        player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new KittedMenu(INVENTORY.get(),
                        containerId, inventory, slots, () -> opener.getData(KittedAttachments.INVENTORY)),
                        Component.translatable("container.kitted.inventory")),
                buffer -> SlotsPayload.CODEC.encode(buffer, new SlotsPayload(slots)));
    }
}
