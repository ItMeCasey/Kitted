package com.itmecasey.kitted.script;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** What a script listener is given. For {@code visual}, the slot is a clothing slot and the stack is empty. */
public final class ScriptEvent {
    private final LivingEntity player;
    private final String slot;
    private final int index;
    private final ItemStack stack;
    private boolean cancelled;

    ScriptEvent(LivingEntity player, String slot, int index, ItemStack stack) {
        this.player = player;
        this.slot = slot;
        this.index = index;
        this.stack = stack;
    }

    public LivingEntity player() {
        return player;
    }

    public String slot() {
        return slot;
    }

    public int index() {
        return index;
    }

    public ItemStack stack() {
        return stack;
    }

    public String item() {
        return ScriptHooks.idOf(stack);
    }

    /** Refuses the item; only {@code can_equip} listens to this. */
    public void cancel() {
        cancelled = true;
    }

    public boolean isCancelled() {
        return cancelled;
    }
}
