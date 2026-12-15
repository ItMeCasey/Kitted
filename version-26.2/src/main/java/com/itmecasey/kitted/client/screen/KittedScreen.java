package com.itmecasey.kitted.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.kitted.menu.EquipmentSlotView;
import com.itmecasey.kitted.menu.KittedMenu;
import com.itmecasey.kitted.menu.KittedMenu.Tab;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.VisualMode;
import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.client.gui.screens.recipebook.CraftingRecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The inventory: tabs for equipment, accessories and crafting around the vanilla main inventory and hotbar. */
public final class KittedScreen extends AbstractRecipeBookScreen<KittedMenu> {
    /** What the screen needs from the loader: the local player's equipment and a way to send the toggle. */
    public record Supplies(Supplier<KittedInventory> inventory, Consumer<VisualTogglePayload> toggle) {
    }

    private static final int TAB_HEIGHT = 14;
    private static final Glyph ARMOR_GLYPH = Glyph.MODE_OPEN;
    private static final Glyph CLOTHING_GLYPH = Glyph.ITEMS;
    private static final Glyph HIDDEN_GLYPH = Glyph.MODE_BLOCKED;
    private static final int SCROLL_X = 82;
    private static final int SCROLL_TOP = 8;
    private static final int SCROLL_HEIGHT = KittedMenu.ACCESSORY_ROWS * 18;

    private final Supplies supplies;
    private final RecipeBookComponent<?> book;
    private final EffectsInInventory effects;
    private final List<FaceButton> tabs = new ArrayList<>();
    private final List<FaceButton> eyes = new ArrayList<>();
    private FaceButton global;
    private ImageButton bookButton;
    /** Degrees the preview is turned from facing the viewer. */
    private float previewTurn;
    private boolean turning;
    private boolean turned;
    private boolean scrolling;

    public KittedScreen(KittedMenu menu, Inventory inventory, Component title, Supplies supplies) {
        this(menu, inventory, title, supplies, new CraftingRecipeBookComponent(menu));
    }

    private KittedScreen(KittedMenu menu, Inventory inventory, Component title, Supplies supplies,
            RecipeBookComponent<?> book) {
        super(menu, book, inventory, title);
        this.book = book;
        this.supplies = supplies;
        this.effects = new EffectsInInventory(this);
    }

    @Override
    protected void init() {
        super.init();
        bookButton = children().stream().filter(ImageButton.class::isInstance).map(ImageButton.class::cast)
                .findFirst().orElse(null);
        tabs.clear();
        eyes.clear();
        for (Tab tab : Tab.values()) {
            Component name = Component.translatable("kitted.tab." + tab.name().toLowerCase(Locale.ROOT));
            tabs.add(addRenderableWidget(FaceButton.text(font.width(name) + 8, TAB_HEIGHT, () -> name,
                    () -> menu.tab() == tab, () -> open(tab))));
        }
        for (BodyPart part : BodyPart.values()) {
            eyes.add(addRenderableWidget(FaceButton.glyph(12, () -> glyph(mode(part)),
                    () -> supplies.toggle().accept(new VisualTogglePayload(part.ordinal())))));
        }
        global = addRenderableWidget(FaceButton.text(86, 12,
                () -> visualText(VisualModeMask.global(supplies.inventory().get().visualModeMask())), () -> false,
                () -> supplies.toggle().accept(new VisualTogglePayload(VisualTogglePayload.GLOBAL))));
        open(menu.tab());
    }

    /** Switches tab. The recipe book belongs to the grid, so it closes where the grid is not shown. */
    public void open(Tab tab) {
        if (tab == Tab.ACCESSORIES && book.isVisible()) {
            book.toggleVisibility();
            leftPos = book.updateScreenPosition(width, imageWidth);
        }
        menu.show(tab, menu.scrollRow());
        place();
    }

    /** Puts the widgets where the panel is now. */
    private void place() {
        int x = leftPos;
        for (FaceButton tab : tabs) {
            tab.setPosition(x, topPos - TAB_HEIGHT);
            x += tab.getWidth() + 2;
        }
        Tab tab = menu.tab();
        for (int i = 0; i < eyes.size(); i++) {
            FaceButton eye = eyes.get(i);
            BodyPart part = BodyPart.values()[i];
            eye.visible = tab == Tab.EQUIPMENT;
            eye.setPosition(leftPos + 7, topPos + 10 + i * 18);
            eye.setTooltip(Tooltip.create(Component.translatable("kitted.visual.part",
                    SlotNames.of(Identifier.parse(part.clothingSlotId())), modeName(mode(part)))));
        }
        global.visible = tab != Tab.CRAFTING;
        global.setPosition(leftPos + (tab == Tab.ACCESSORIES ? 87 : 58), topPos + 68);
        if (bookButton != null) {
            bookButton.visible = tab == Tab.CRAFTING;
            bookButton.active = bookButton.visible;
            ScreenPosition position = getRecipeBookButtonPosition();
            bookButton.setPosition(position.x(), position.y());
        }
    }

    private VisualMode mode(BodyPart part) {
        return VisualModeMask.get(supplies.inventory().get().visualModeMask(), part);
    }

    private static Glyph glyph(VisualMode mode) {
        return switch (mode) {
            case ARMOR -> ARMOR_GLYPH;
            case CLOTHING -> CLOTHING_GLYPH;
            case HIDDEN -> HIDDEN_GLYPH;
        };
    }

    private static Component modeName(VisualMode mode) {
        return Component.translatable("kitted.visual." + mode.name().toLowerCase(Locale.ROOT));
    }

    private static Component visualText(VisualMode mode) {
        return Component.translatable("kitted.visual", modeName(mode));
    }

    @Override
    public void containerTick() {
        super.containerTick();
        // The recipe book moves the panel, and the mask changes when the server answers.
        place();
    }

    @Override
    protected ScreenPosition getRecipeBookButtonPosition() {
        return new ScreenPosition(leftPos + 24, topPos + 34);
    }

    @Override
    protected boolean isBiggerResultSlot() {
        return false;
    }

    @Override
    public boolean showsActiveEffects() {
        return effects.canSeeEffects();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        effects.extractRenderState(graphics, mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        Canvas canvas = Canvas.of(graphics);
        Panels.panel(canvas, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            if (!slot.isActive()) continue;
            Panels.slot(canvas, leftPos + slot.x - 1, topPos + slot.y - 1);
            if (slot instanceof EquipmentSlotView view && !slot.hasItem()) emptyIcon(graphics, canvas, view);
        }
        switch (menu.tab()) {
            case EQUIPMENT -> preview(graphics, canvas, 62, 8, 132, 66);
            case ACCESSORIES -> {
                preview(graphics, canvas, 106, 8, 168, 66);
                scrollBar(canvas);
            }
            case CRAFTING -> canvas.glyphIn(Glyph.ARROW_RIGHT, leftPos + 102, topPos + 35, 16, 16,
                    canvas.color(Theme.Color.TEXT_MUTED));
        }
    }

    /** The slot's sprite if one exists; clothing places show the clothing glyph, others stay blank. */
    private void emptyIcon(GuiGraphicsExtractor graphics, Canvas canvas, EquipmentSlotView view) {
        int x = leftPos + view.x;
        int y = topPos + view.y;
        Identifier icon = Identifier.tryParse(view.icon());
        if (icon != null && minecraft.getResourceManager()
                .getResource(icon.withPath(path -> "textures/gui/sprites/" + path + ".png")).isPresent()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon, x, y, 16, 16);
        } else if (view.icon().equals("kitted:slot/clothing")) {
            canvas.glyphIn(CLOTHING_GLYPH, x, y, 16, 16, canvas.color(Theme.Color.TEXT_MUTED));
        }
    }

    private void preview(GuiGraphicsExtractor graphics, Canvas canvas, int left, int top, int right, int bottom) {
        int x0 = leftPos + left;
        int y0 = topPos + top;
        int x1 = leftPos + right;
        int y1 = topPos + bottom;
        canvas.fill(x0, y0, x1, y1, 0xFF000000);
        var renderer = minecraft.getEntityRenderDispatcher().getRenderer(minecraft.player);
        EntityRenderState state = renderer.createRenderState(minecraft.player, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180 + previewTurn;
            living.yRot = 0;
            living.xRot = 0;
            living.boundingBoxWidth /= living.scale;
            living.boundingBoxHeight /= living.scale;
            living.scale = 1;
        }
        graphics.entity(state, 26, new Vector3f(0, state.boundingBoxHeight / 2 + 0.0625F, 0),
                new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(), x0, y0, x1, y1);
    }

    private void scrollBar(Canvas canvas) {
        if (menu.maxScrollRow() == 0) return;
        int x = leftPos + SCROLL_X;
        int y = topPos + SCROLL_TOP;
        canvas.fill(x, y, x + 4, y + SCROLL_HEIGHT, canvas.color(Theme.Color.TRACK));
        int rows = menu.maxScrollRow() + KittedMenu.ACCESSORY_ROWS;
        int thumb = Math.max(8, SCROLL_HEIGHT * KittedMenu.ACCESSORY_ROWS / rows);
        int offset = (SCROLL_HEIGHT - thumb) * menu.scrollRow() / menu.maxScrollRow();
        canvas.fill(x, y + offset, x + 4, y + offset + thumb, canvas.color(Theme.Color.ACCENT));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        if (hoveredSlot instanceof EquipmentSlotView view && !view.hasItem() && menu.getCarried().isEmpty()) {
            graphics.setTooltipForNextFrame(SlotNames.of(view.place().slotId()), mouseX, mouseY);
        }
    }

    private boolean over(double x, double y, int left, int top, int right, int bottom) {
        return x >= leftPos + left && x < leftPos + right && y >= topPos + top && y < topPos + bottom;
    }

    private boolean overPreview(double x, double y) {
        return switch (menu.tab()) {
            case EQUIPMENT -> over(x, y, 62, 8, 132, 66);
            case ACCESSORIES -> over(x, y, 106, 8, 168, 66);
            case CRAFTING -> false;
        };
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (overPreview(event.x(), event.y()) && menu.getCarried().isEmpty()) {
            turning = true;
            turned = false;
            return true;
        }
        if (menu.tab() == Tab.ACCESSORIES && menu.maxScrollRow() > 0
                && over(event.x(), event.y(), SCROLL_X, SCROLL_TOP, SCROLL_X + 4, SCROLL_TOP + SCROLL_HEIGHT)) {
            scrolling = true;
            scrollTo(event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (turning) {
            previewTurn = (previewTurn + (float) dx * 3) % 360;
            turned |= dx != 0;
            return true;
        }
        if (scrolling) {
            scrollTo(event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (turning) {
            // A click without a drag turns a quarter.
            if (!turned) previewTurn = (previewTurn + 90) % 360;
            turning = false;
            return true;
        }
        if (scrolling) {
            scrolling = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (menu.tab() == Tab.ACCESSORIES && menu.maxScrollRow() > 0 && over(x, y, 7, 7, 87, 81)) {
            menu.show(Tab.ACCESSORIES, menu.scrollRow() - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    private void scrollTo(double y) {
        double share = (y - topPos - SCROLL_TOP) / SCROLL_HEIGHT;
        menu.show(Tab.ACCESSORIES, (int) Math.round(share * menu.maxScrollRow()));
    }

    @Override
    protected boolean hasClickedOutside(double x, double y, int left, int top) {
        for (FaceButton tab : tabs) if (tab.isMouseOver(x, y)) return false;
        return super.hasClickedOutside(x, y, left, top);
    }

    /** What sticks out of the panel, for recipe viewers to keep clear. */
    public List<ScreenRectangle> extraAreas() {
        if (tabs.isEmpty()) return List.of();
        FaceButton last = tabs.getLast();
        return List.of(new ScreenRectangle(leftPos, topPos - TAB_HEIGHT, last.getX() + last.getWidth() - leftPos, TAB_HEIGHT));
    }

    public float previewTurn() {
        return previewTurn;
    }
}
