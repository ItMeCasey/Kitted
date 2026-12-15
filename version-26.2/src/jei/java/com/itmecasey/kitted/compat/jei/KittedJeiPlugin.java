package com.itmecasey.kitted.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.itmecasey.kitted.client.screen.KittedScreen;
import com.itmecasey.kitted.menu.KittedMenu;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/** JEI, and BEI through its JEI bridge: keeps the tabs clear and lets "+" fill the 2x2 grid. */
@JeiPlugin
public final class KittedJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath("kitted", "jei");
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(KittedScreen.class, new IGuiContainerHandler<KittedScreen>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(KittedScreen screen) {
                return screen.extraAreas().stream()
                        .map(area -> new Rect2i(area.left(), area.top(), area.width(), area.height())).toList();
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        IRecipeTransferHandlerHelper helper = registration.getTransferHelper();
        @SuppressWarnings("unchecked")
        MenuType<KittedMenu> type = (MenuType<KittedMenu>) net.minecraft.core.registries.BuiltInRegistries.MENU
                .getValue(Identifier.fromNamespaceAndPath("kitted", "inventory"));
        IRecipeTransferInfo<KittedMenu, RecipeHolder<CraftingRecipe>> info = helper.createBasicRecipeTransferInfo(
                KittedMenu.class, type, RecipeTypes.CRAFTING, KittedMenu.GRID_START, 4, KittedMenu.MAIN_START, 36);
        registration.addRecipeTransferHandler(
                new SmallGrid(helper, helper.createUnregisteredRecipeTransferHandler(info), type), RecipeTypes.CRAFTING);
    }

    /** JEI lays crafting recipes out on 3x3; only those inside the top left 2x2 fit this grid. */
    private record SmallGrid(IRecipeTransferHandlerHelper helper,
            IRecipeTransferHandler<KittedMenu, RecipeHolder<CraftingRecipe>> basic, MenuType<KittedMenu> type)
            implements IRecipeTransferHandler<KittedMenu, RecipeHolder<CraftingRecipe>> {
        private static final List<Integer> CORNER = List.of(0, 1, 3, 4);

        @Override
        public Class<KittedMenu> getContainerClass() {
            return KittedMenu.class;
        }

        @Override
        public Optional<MenuType<KittedMenu>> getMenuType() {
            return Optional.of(type);
        }

        @Override
        public IRecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
            return RecipeTypes.CRAFTING;
        }

        @Override
        public IRecipeTransferError transferRecipe(KittedMenu menu, RecipeHolder<CraftingRecipe> recipe,
                IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
            List<IRecipeSlotView> inputs = slots.getSlotViews(RecipeIngredientRole.INPUT);
            List<IRecipeSlotView> corner = new ArrayList<>();
            for (int i = 0; i < inputs.size(); i++) {
                if (CORNER.contains(i)) corner.add(inputs.get(i));
                else if (!inputs.get(i).isEmpty()) {
                    return helper.createUserErrorWithTooltip(
                            Component.translatable("jei.tooltip.error.recipe.transfer.too.large.player.inventory"));
                }
            }
            return basic.transferRecipe(menu, recipe, helper.createRecipeSlotsView(corner), player, maxTransfer,
                    doTransfer);
        }
    }
}
