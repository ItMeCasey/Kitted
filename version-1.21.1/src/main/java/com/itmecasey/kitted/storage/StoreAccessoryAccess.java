package com.itmecasey.kitted.storage;

import java.util.List;

import com.itmecasey.kitted.api.spi.AccessoryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Backs {@code AccessoryHelper}; found through {@code META-INF/services}. */
public final class StoreAccessoryAccess implements AccessoryAccess {
    @Override
    public List<ItemStack> equipped(LivingEntity wearer, ResourceLocation slotId) {
        if (!(wearer instanceof Player player)) return List.of();
        int size = SlotRules.size(slotId, player.level().isClientSide());
        return size == 0 ? List.of() : KittedStore.of(player).view(slotId, size);
    }
}
