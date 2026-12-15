package com.itmecasey.kitted.compat.rei;

import java.util.List;
import java.util.stream.IntStream;

import com.itmecasey.kitted.client.screen.KittedScreen;
import com.itmecasey.kitted.menu.KittedMenu;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones;
import me.shedaniel.rei.api.client.registry.transfer.TransferHandlerRegistry;
import me.shedaniel.rei.api.client.registry.transfer.simple.SimpleTransferHandler;
import me.shedaniel.rei.api.common.entry.InputIngredient;
import me.shedaniel.rei.api.common.entry.type.VanillaEntryTypes;
import me.shedaniel.rei.api.common.transfer.info.stack.SlotAccessor;
import me.shedaniel.rei.forge.REIPluginClient;
import me.shedaniel.rei.plugin.common.BuiltinPlugin;
import me.shedaniel.rei.plugin.common.displays.crafting.CraftingDisplay;
import net.minecraft.world.item.ItemStack;

/** REI: keeps the tabs clear and lets "+" fill the 2x2 grid. */
@REIPluginClient
public final class KittedReiPlugin implements REIClientPlugin {
    @Override
    public void registerExclusionZones(ExclusionZones zones) {
        zones.register(KittedScreen.class, screen -> screen.extraAreas().stream()
                .map(area -> new Rectangle(area.left(), area.top(), area.width(), area.height())).toList());
    }

    @Override
    public void registerTransferHandlers(TransferHandlerRegistry registry) {
        registry.register(new Grid());
    }

    private static final class Grid implements SimpleTransferHandler {
        @Override
        public ApplicabilityResult checkApplicable(Context context) {
            boolean fits = context.getMenu() instanceof KittedMenu
                    && context.getDisplay().getCategoryIdentifier().equals(BuiltinPlugin.CRAFTING)
                    && context.getDisplay() instanceof CraftingDisplay display
                    && display.getInputWidth(3, 3) <= 2 && display.getInputHeight(3, 3) <= 2;
            return fits ? ApplicabilityResult.createApplicable() : ApplicabilityResult.createNotApplicable();
        }

        @Override
        public Iterable<SlotAccessor> getInputSlots(Context context) {
            return slots(context, KittedMenu.GRID_START, KittedMenu.ARMOR_START);
        }

        @Override
        public Iterable<SlotAccessor> getInventorySlots(Context context) {
            return slots(context, KittedMenu.MAIN_START, KittedMenu.OFFHAND);
        }

        @Override
        public List<InputIngredient<ItemStack>> getInputsIndexed(Context context) {
            return ((CraftingDisplay) context.getDisplay()).getInputIngredients(2, 2).stream()
                    .map(input -> InputIngredient.withType(input, VanillaEntryTypes.ITEM)).toList();
        }

        private static List<SlotAccessor> slots(Context context, int from, int to) {
            return IntStream.range(from, to).mapToObj(i -> SlotAccessor.fromSlot(context.getMenu().slots.get(i))).toList();
        }
    }
}
