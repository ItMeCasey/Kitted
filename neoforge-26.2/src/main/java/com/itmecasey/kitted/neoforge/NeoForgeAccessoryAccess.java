package com.itmecasey.kitted.neoforge;

import java.util.List;

import com.itmecasey.kitted.api.spi.AccessoryAccess;
import com.itmecasey.kitted.storage.SlotRules;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Backs {@code AccessoryHelper}; found through {@code META-INF/services}. */
public final class NeoForgeAccessoryAccess implements AccessoryAccess {
    @Override
    public List<ItemStack> equipped(LivingEntity wearer, Identifier slotId) {
        if (!(wearer instanceof Player player)) return List.of();
        int size = SlotRules.size(slotId, player.level().isClientSide());
        return size == 0 ? List.of() : player.getData(KittedAttachments.INVENTORY).view(slotId, size);
    }
}
