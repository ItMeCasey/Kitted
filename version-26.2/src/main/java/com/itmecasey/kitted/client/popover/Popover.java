package com.itmecasey.kitted.client.popover;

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
import com.itmecasey.kitted.menu.KittedSlots;
import com.itmecasey.kitted.net.PopoverPayload;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.VisualMode;
import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;

/**
 * The popover on the vanilla inventory screen: a glyph in the corner of the player view opens a panel beside the screen
 * with the clothing places, the buttons that choose what each body part shows, and the accessory places. The screen is
 * vanilla's own; this only adds widgets to it and moves our slots, which are already in its menu.
 */
public final class Popover {
    public static final int WIDTH = 132;
    public static final int HEIGHT = 104;
    private static final int GAP = 3;
    private static final int GRID_X = 44;
    private static final int COLUMNS = 4;
    private static final int ROWS = 4;
    private static final int SCROLL_X = 118;
    private static final int TOP = 8;

    /** What the popover needs from the loader. */
    public record Link(Supplier<KittedInventory> equipment, Consumer<VisualTogglePayload> toggle,
            Consumer<PopoverPayload> state) {
    }

    private static Popover current;

    private final AbstractContainerScreen<?> screen;
    private final Link link;
    private final FaceButton glyph;
    private final List<FaceButton> eyes = new ArrayList<>();
    private final FaceButton global;
    private boolean open;
    private int scroll;
    private boolean scrolling;
    private int left;
    private int top;

    private Popover(AbstractContainerScreen<?> screen, Link link, Popover before) {
        this.screen = screen;
        this.link = link;
        this.open = before != null && before.screen == screen && before.open;
        this.scroll = before != null && before.screen == screen ? before.scroll : 0;
        glyph = FaceButton.glyph(12, () -> Glyph.MENU, this::toggle);
        glyph.setTooltip(Tooltip.create(Component.translatable("kitted.open")));
        for (BodyPart part : BodyPart.values()) {
            FaceButton eye = FaceButton.glyph(12, () -> glyph(mode(part)),
                    () -> link.toggle().accept(new VisualTogglePayload(part.ordinal())));
            eyes.add(eye);
        }
        global = FaceButton.text(WIDTH - 12, 12,
                () -> Component.translatable("kitted.visual",
                        modeName(VisualModeMask.global(link.equipment().get().visualModeMask()))),
                () -> false, () -> link.toggle().accept(new VisualTogglePayload(VisualTogglePayload.GLOBAL)));
        KittedSlots.client = this::shows;
    }

    /** Called when the screen is set up (also on a resize): builds the widgets and adds them to the screen. */
    public static Popover attach(AbstractContainerScreen<?> screen, Link link, Consumer<AbstractWidget> add) {
        Popover popover = new Popover(screen, link, current);
        current = popover;
        add.accept(popover.glyph);
        popover.eyes.forEach(add);
        add.accept(popover.global);
        popover.link.state().accept(new PopoverPayload(popover.open));
        return popover;
    }

    public static Popover current() {
        return current;
    }

    /** Called when the screen closes. */
    public static void detach(Object screen) {
        if (current != null && current.screen == screen) {
            current.link.state().accept(new PopoverPayload(false));
            current = null;
            KittedSlots.client = ordinal -> false;
        }
    }

    public boolean isOpen() {
        return open;
    }

    public void toggle() {
        open = !open;
        link.state().accept(new PopoverPayload(open));
    }

    // ---- layout ----

    /** Which side of the screen has room: not where the recipe book is. (Potion effects are drawn on the right.) */
    private void place() {
        int panelLeft = screen.getLeftPos();
        int panelRight = panelLeft + screen.getImageWidth();
        boolean bookOpen = panelLeft != (screen.width - screen.getImageWidth()) / 2;
        boolean leftFree = !bookOpen && panelLeft >= WIDTH + GAP;
        boolean rightFree = panelRight + GAP + WIDTH <= screen.width;
        int panelTop = screen.getTopPos();
        int panelBottom = panelTop + screen.getImageHeight();
        top = panelTop;
        if (leftFree) {
            left = panelLeft - GAP - WIDTH;
        } else if (panelBottom + GAP + HEIGHT <= screen.height) {
            // The left is taken (recipe book, potion effects, a small window): under the panel, before the right, which
            // is where item list mods put their panel.
            left = panelLeft;
            top = panelBottom + GAP;
        } else if (panelTop - GAP - HEIGHT >= 0) {
            left = panelLeft;
            top = panelTop - GAP - HEIGHT;
        } else if (rightFree) {
            left = panelRight + GAP;
        } else {
            // No room anywhere: beside the panel on the roomier side, over its edge.
            left = panelLeft > screen.width - panelRight ? panelLeft - GAP - WIDTH : panelRight + GAP;
        }
        left = Math.max(0, Math.min(left, screen.width - WIDTH));
    }

    private void layoutSlots() {
        for (Slot slot : screen.getMenu().slots) {
            if (!(slot instanceof EquipmentSlotView view)) continue;
            int ordinal = view.ordinal();
            int x;
            int y;
            if (ordinal < KittedSlots.CLOTHING) {
                x = 20;
                y = TOP + ordinal * 18;
            } else {
                int place = ordinal - KittedSlots.CLOTHING;
                x = GRID_X + 1 + place % COLUMNS * 18;
                y = TOP + (place / COLUMNS - scroll) * 18;
            }
            slot.x = left + x - screen.getLeftPos();
            slot.y = top + y - screen.getTopPos();
        }
    }

    /** Whether the slot with this number is on screen. */
    public boolean shows(int ordinal) {
        if (!open) return false;
        if (ordinal < KittedSlots.CLOTHING) return true;
        int place = ordinal - KittedSlots.CLOTHING;
        if (place >= accessoryPlaces()) return false;
        int row = place / COLUMNS - scroll;
        return row >= 0 && row < ROWS;
    }

    private int accessoryPlaces() {
        return Math.max(0, KittedSlots.places(true).size() - KittedSlots.CLOTHING);
    }

    private int maxScroll() {
        return Math.max(0, (accessoryPlaces() + COLUMNS - 1) / COLUMNS - ROWS);
    }

    /** Rectangles the popover covers, for recipe viewers to keep clear. */
    public static List<ScreenRectangle> extraAreas() {
        if (current == null || !current.open) return List.of();
        return List.of(new ScreenRectangle(current.left, current.top, WIDTH, HEIGHT));
    }

    // ---- drawing ----

    /** Before the screen draws its slots: positions everything and draws the panel and the slot frames. */
    public void extractBackground(GuiGraphicsExtractor graphics) {
        place();
        glyph.setPosition(screen.getLeftPos() + 27, screen.getTopPos() + 9);
        glyph.visible = true;
        for (FaceButton eye : eyes) eye.visible = open;
        global.visible = open;
        if (!open) return;
        for (int i = 0; i < eyes.size(); i++) {
            BodyPart part = BodyPart.values()[i];
            FaceButton eye = eyes.get(i);
            eye.setPosition(left + 6, top + TOP + i * 18 + 2);
            eye.setTooltip(Tooltip.create(Component.translatable("kitted.visual.part",
                    SlotNames.of(Identifier.parse(part.clothingSlotId())), modeName(mode(part)))));
        }
        global.setPosition(left + 6, top + HEIGHT - 18);
        layoutSlots();

        Canvas canvas = Canvas.of(graphics);
        Panels.panel(canvas, left, top, WIDTH, HEIGHT);
        for (Slot slot : screen.getMenu().slots) {
            if (!(slot instanceof EquipmentSlotView view) || !slot.isActive()) continue;
            int x = screen.getLeftPos() + slot.x;
            int y = screen.getTopPos() + slot.y;
            Panels.slot(canvas, x - 1, y - 1);
            if (!slot.hasItem()) emptyIcon(graphics, canvas, view, x, y);
        }
        scrollBar(canvas);
    }

    private void emptyIcon(GuiGraphicsExtractor graphics, Canvas canvas, EquipmentSlotView view, int x, int y) {
        String icon = view.icon();
        Identifier sprite = Identifier.tryParse(icon);
        Minecraft minecraft = Minecraft.getInstance();
        if (sprite != null && minecraft.getResourceManager()
                .getResource(sprite.withPath(path -> "textures/gui/sprites/" + path + ".png")).isPresent()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, 16, 16);
        } else {
            canvas.glyphIn(emptyGlyph(icon), x, y, 16, 16, canvas.color(Theme.Color.TEXT_MUTED));
        }
    }

    /**
     * What an empty place shows when its icon is not a sprite: the clothing shirt, or the Core glyph named like the last
     * part of the icon id ({@code kitted:slot/ring} is the ring), or the cut gem.
     */
    private static Glyph emptyGlyph(String icon) {
        if (icon.equals(KittedSlots.CLOTHING_ICON)) return Glyph.SHIRT;
        String name = icon.substring(icon.lastIndexOf('/') + 1);
        return Glyph.ATLAS.contains(name) ? Glyph.named(name) : Glyph.ACCESSORY;
    }

    private void scrollBar(Canvas canvas) {
        if (maxScroll() == 0) return;
        int x = left + SCROLL_X;
        int y = top + TOP;
        int height = ROWS * 18;
        canvas.fill(x, y, x + 4, y + height, canvas.color(Theme.Color.TRACK));
        int rows = maxScroll() + ROWS;
        int thumb = Math.max(8, height * ROWS / rows);
        int offset = (height - thumb) * scroll / maxScroll();
        canvas.fill(x, y + offset, x + 4, y + offset + thumb, canvas.color(Theme.Color.ACCENT));
    }

    /** After the screen: the name of an empty place under the mouse. */
    public void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!open || !(slotAt(mouseX, mouseY) instanceof EquipmentSlotView view) || view.hasItem()
                || !screen.getMenu().getCarried().isEmpty() || view.place() == null) return;
        graphics.setTooltipForNextFrame(SlotNames.of(view.place().slotId()), mouseX, mouseY);
    }

    // ---- input ----

    private boolean over(double x, double y) {
        return open && x >= left && x < left + WIDTH && y >= top && y < top + HEIGHT;
    }

    /** True if a click on the popover's own background must not reach the screen, which would drop the held item. */
    public boolean swallowsClick(double x, double y) {
        if (!over(x, y)) return false;
        if (global.isMouseOver(x, y) || eyes.stream().anyMatch(eye -> eye.isMouseOver(x, y))) return false;
        return !(slotAt(x, y) instanceof EquipmentSlotView);
    }

    private Slot slotAt(double x, double y) {
        for (Slot slot : screen.getMenu().slots) {
            int sx = screen.getLeftPos() + slot.x;
            int sy = screen.getTopPos() + slot.y;
            if (slot.isActive() && x >= sx && x < sx + 16 && y >= sy && y < sy + 16) return slot;
        }
        return null;
    }

    /** A press on the scroll bar. True if it was one. */
    public boolean pressScroll(double x, double y) {
        if (!open || maxScroll() == 0 || x < left + SCROLL_X || x >= left + SCROLL_X + 4 || y < top + TOP
                || y >= top + TOP + ROWS * 18) return false;
        scrolling = true;
        dragScroll(y);
        return true;
    }

    public boolean dragScroll(double y) {
        if (!scrolling) return false;
        double share = (y - top - TOP) / (ROWS * 18);
        scroll = Math.max(0, Math.min(maxScroll(), (int) Math.round(share * maxScroll())));
        return true;
    }

    public boolean releaseScroll() {
        boolean was = scrolling;
        scrolling = false;
        return was;
    }

    /** The mouse wheel over the accessory grid. */
    public boolean wheel(double x, double y, double amount) {
        if (!open || maxScroll() == 0 || x < left + GRID_X - 2 || x >= left + SCROLL_X + 4 || y < top + TOP - 2
                || y >= top + TOP + ROWS * 18 + 2) return false;
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(amount)));
        return true;
    }

    // ---- state ----

    private VisualMode mode(BodyPart part) {
        return VisualModeMask.get(link.equipment().get().visualModeMask(), part);
    }

    private static Glyph glyph(VisualMode mode) {
        return switch (mode) {
            case ARMOR -> Glyph.HELMET;
            case CLOTHING -> Glyph.SHIRT;
            case HIDDEN -> Glyph.EYE_OFF;
        };
    }

    private static Component modeName(VisualMode mode) {
        return Component.translatable("kitted.visual." + mode.name().toLowerCase(Locale.ROOT));
    }

    // ---- where things are, for tests ----

    public int[] glyphCenter() {
        return new int[] {glyph.getX() + 6, glyph.getY() + 6};
    }

    public int[] eyeCenter(int part) {
        return new int[] {eyes.get(part).getX() + 6, eyes.get(part).getY() + 6};
    }

    public int[] globalCenter() {
        return new int[] {global.getX() + global.getWidth() / 2, global.getY() + 6};
    }

    public int[] slotCenter(int ordinal) {
        Slot slot = screen.getMenu().slots.get(KittedSlots.START + ordinal);
        return new int[] {screen.getLeftPos() + slot.x + 8, screen.getTopPos() + slot.y + 8};
    }

    public int left() {
        return left;
    }

    public int scrollRow() {
        return scroll;
    }
}
