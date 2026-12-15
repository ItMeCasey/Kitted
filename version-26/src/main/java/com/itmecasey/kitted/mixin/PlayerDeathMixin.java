package com.itmecasey.kitted.mixin;

import java.util.ArrayList;
import java.util.List;

import com.itmecasey.kitted.saved.EquipmentSync;
import com.itmecasey.kitted.storage.StorageLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric has no event for a player's death drops. After the vanilla inventory has been thrown out, the clothing and
 * accessories are thrown out too (unless keepInventory is on).
 */
@Mixin(Player.class)
abstract class PlayerDeathMixin {
    @Inject(method = "dropEquipment", at = @At("RETURN"))
    private void kitted$dropWorn(ServerLevel level, CallbackInfo info) {
        if (!((Object) this instanceof ServerPlayer player)) return;
        List<ItemEntity> drops = new ArrayList<>();
        StorageLogic.addDeathDrops(player, drops, EquipmentSync::send);
        for (ItemEntity item : drops) level.addFreshEntity(item);
    }
}
