package com.itmecasey.kitted.neoforge;

import java.util.function.Supplier;

import com.itmecasey.kitted.storage.KittedInventory;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class KittedAttachments {
    static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, KittedNeoForge.ID);

    /**
     * Copied to the new player after death as it is: without keepInventory the items have already been moved to the
     * death drops by then, so only the visual mode comes along.
     */
    public static final Supplier<AttachmentType<KittedInventory>> INVENTORY = TYPES.register("inventory",
            () -> AttachmentType.builder(KittedInventory::new)
                    .serialize(new IAttachmentSerializer<KittedInventory>() {
                        @Override
                        public KittedInventory read(IAttachmentHolder holder, ValueInput input) {
                            KittedInventory inventory = new KittedInventory();
                            inventory.load(input);
                            return inventory;
                        }

                        @Override
                        public boolean write(KittedInventory inventory, ValueOutput output) {
                            if (inventory.isDefault()) return false;
                            inventory.save(output);
                            return true;
                        }
                    })
                    .copyOnDeath()
                    // NeoForge syncs as soon as the data is first read, and stand-in players made by other mods have
                    // no connection to sync to.
                    .sync((holder, to) -> to.connection != null, KittedInventory.STREAM_CODEC)
                    .build());

    private KittedAttachments() {
    }
}
