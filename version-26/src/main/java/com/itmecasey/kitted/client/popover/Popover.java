package com.itmecasey.kitted.client.popover;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.client.widget.ScrollBar;
import com.itmecasey.barelycore.api.client.widget.Scroller;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.tooltip.TooltipLines;
import com.itmecasey.barelycore.api.theme.Theme;
import com.itmecasey.kitted.menu.EquipmentSlotView;
import com.itmecasey.kitted.menu.KittedSlots;
import com.itmecasey.kitted.net.PopoverPayload;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.storage.KittedInventory;
import com.itmecasey.kitted.visual.BodyPart;
import com.itmecasey.kitted.visual.VisualMode;
import com.itmecasey.kitted.visual.VisualModeMask;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.LinkedHashMap;
import java.util.Map;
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
    /** The width without the accessory grid's columns. */
    private static final int BASE_WIDTH = 60;
    public static final int HEIGHT = 104;
    private static final int GAP = 3;
    private static final int GRID_X = 44;
    private static final int MAX_COLUMNS = 4;
    private static final int ROWS = 4;
    private static final int ROW = 18;
    private static final int TOP = 8;

    /** What the popover needs from the loader. */
    public record Link(Supplier<KittedInventory> equipment, Consumer<VisualTogglePayload> toggle,
            Consumer<PopoverPayload> state) {
    }

    private static Popover current;

    private final AbstractContainerScreen<?> screen;
    private final Link link;
    private final GlyphButton glyph;
    private final List<FaceButton> eyes = new ArrayList<>();
    private final TextButton global;
    private final Scroller scroller;
    private final ScrollBar scrollBar;
    private boolean open;
    private int left;
    private int top;
    private int columns = MAX_COLUMNS;

    private int width() {
        return BASE_WIDTH + columns * 18;
    }

    private int scrollX() {
        return GRID_X + columns * 18 + 2;
    }

    private Popover(AbstractContainerScreen<?> screen, Link link, Popover before) {
        this.screen = screen;
        this.link = link;
        this.open = before != null && before.screen == screen && before.open;
        // Core's own widgets for what Core has: the opener, the text button and the scroll bar.
        glyph = GlyphButton.plain(0, 0, GlyphButton.SIZE, Glyph.MENU, () -> open, this::toggle,
                Component.translatable("kitted.open"));
        scroller = new Scroller(() -> rows() * ROW, ROWS * ROW, ROW);
        if (before != null && before.screen == screen) scroller.to(before.scroller.value());
        scrollBar = new ScrollBar(0, 0, ROWS * ROW, scroller);
        for (BodyPart part : BodyPart.values()) {
            FaceButton eye = FaceButton.glyph(12, () -> glyph(mode(part)),
                    () -> link.toggle().accept(new VisualTogglePayload(part.ordinal())));
            eyes.add(eye);
        }
        global = new TextButton(0, 0, width() - 12, Component.empty(),
                () -> link.toggle().accept(new VisualTogglePayload(VisualTogglePayload.GLOBAL)));
        KittedSlots.client = this::shows;
    }

    /** Called when the screen is set up (also on a resize): builds the widgets and adds them to the screen. */
    public static Popover attach(AbstractContainerScreen<?> screen, Link link, Consumer<AbstractWidget> add) {
        Popover popover = new Popover(screen, link, current);
        current = popover;
        add.accept(popover.glyph);
        popover.eyes.forEach(add);
        add.accept(popover.global);
        add.accept(popover.scrollBar);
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
        int panelLeft = screen.leftPos;
        int panelRight = panelLeft + screen.imageWidth;
        boolean bookOpen = panelLeft != (screen.width - screen.imageWidth) / 2;
        // On the left whenever it fits there, with fewer grid columns in a narrow window.
        int room = (panelLeft - 2 * GAP - BASE_WIDTH) / 18;
        boolean leftFree = !bookOpen && room >= 1;
        columns = leftFree ? Math.min(MAX_COLUMNS, room) : MAX_COLUMNS;
        boolean rightFree = panelRight + GAP + width() <= screen.width;
        int panelTop = screen.topPos;
        int panelBottom = panelTop + screen.imageHeight;
        top = panelTop;
        if (leftFree) {
            left = panelLeft - GAP - width();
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
            left = panelLeft > screen.width - panelRight ? panelLeft - GAP - width() : panelRight + GAP;
        }
        left = Math.max(0, Math.min(left, screen.width - width()));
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
                x = GRID_X + 1 + place % columns * 18;
                y = TOP + (place / columns - scrollRow()) * ROW;
            }
            slot.x = left + x - screen.leftPos;
            slot.y = top + y - screen.topPos;
        }
    }

    /** Whether the slot with this number is on screen. */
    public boolean shows(int ordinal) {
        if (!open) return false;
        if (ordinal < KittedSlots.CLOTHING) return true;
        int place = ordinal - KittedSlots.CLOTHING;
        if (place >= accessoryPlaces()) return false;
        int row = place / columns - scrollRow();
        return row >= 0 && row < ROWS;
    }

    private int accessoryPlaces() {
        return Math.max(0, KittedSlots.places(true).size() - KittedSlots.CLOTHING);
    }

    private int rows() {
        return (accessoryPlaces() + columns - 1) / columns;
    }

    /** Set once a recipe viewer has asked what to keep clear; the client test reads it. */
    public static volatile boolean areasAsked;

    /** Rectangles the popover covers, for recipe viewers to keep clear. */
    public static List<ScreenRectangle> extraAreas() {
        areasAsked = true;
        if (current == null || !current.open) return List.of();
        return List.of(new ScreenRectangle(current.left, current.top, current.width(), HEIGHT));
    }

    // ---- drawing ----

    /** Before the screen draws its slots: positions everything and draws the panel and the slot frames. */
    public void extractBackground(GuiGraphicsExtractor graphics) {
        place();
        glyph.setPosition(screen.leftPos + 27, screen.topPos + 9);
        glyph.visible = true;
        for (FaceButton eye : eyes) eye.visible = open;
        global.visible = open;
        scrollBar.visible = open && scroller.overflow() > 0;
        if (!open) return;
        for (int i = 0; i < eyes.size(); i++) {
            BodyPart part = BodyPart.values()[i];
            FaceButton eye = eyes.get(i);
            eye.setPosition(left + 6, top + TOP + i * 18 + 2);
            List<Component> tip = new ArrayList<>();
            TooltipLines.value(tip::add, SlotNames.of(Identifier.parse(part.clothingSlotId())), modeName(mode(part)));
            eye.setTooltip(Tooltip.create(tip.get(0)));
        }
        global.setPosition(left + 6, top + HEIGHT - 18);
        global.setWidth(width() - 12);
        global.setMessage(Component.translatable("kitted.visual",
                modeName(VisualModeMask.global(link.equipment().get().visualModeMask()))));
        scrollBar.setPosition(left + scrollX(), top + TOP);
        layoutSlots();

        Canvas canvas = Canvas.of(graphics);
        Panels.panel(canvas, left, top, width(), HEIGHT);
        for (Slot slot : screen.getMenu().slots) {
            if (!(slot instanceof EquipmentSlotView view) || !slot.isActive()) continue;
            int x = screen.leftPos + slot.x;
            int y = screen.topPos + slot.y;
            Panels.slot(canvas, x - 1, y - 1);
            if (!slot.hasItem()) emptyIcon(graphics, canvas, view, x, y);
        }
        Minecraft mc = Minecraft.getInstance();
        int mouseX = (int) (mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / Math.max(1, mc.getWindow().getScreenWidth()));
        int mouseY = (int) (mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / Math.max(1, mc.getWindow().getScreenHeight()));
        extractTooltip(graphics, mouseX, mouseY);
    }

    private void emptyIcon(GuiGraphicsExtractor graphics, Canvas canvas, EquipmentSlotView view, int x, int y) {
        String icon = view.icon();
        Identifier sprite = Identifier.tryParse(icon);
        Minecraft minecraft = Minecraft.getInstance();
        if (sprite != null && minecraft.getResourceManager()
                .getResource(sprite.withPath(path -> "textures/gui/sprites/" + path + ".png")).isPresent()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, 16, 16);
            return;
        }
        int color = canvas.color(Theme.Color.TEXT) & 0x00FFFFFF | 0x60000000;
        canvas.glyphIn(glyphFor(view), x, y, 16, 16, color);
    }

    /** The faded glyph that says what an empty place is for. A slot Kitted does not know gets the gem. */
    private static Glyph glyphFor(EquipmentSlotView view) {
        if (view.place() == null) return Glyph.named("accessory");
        String path = view.place().slotId().getPath();
        return Glyph.named(switch (path) {
            case "clothing_head" -> "helmet";
            case "clothing_chest" -> "shirt";
            case "clothing_legs" -> "leggings";
            case "clothing_feet" -> "boots";
            case "neck" -> "necklace";
            case "back" -> "backpack";
            case "wrist" -> "bracelet";
            default -> Glyph.ATLAS.contains(path) ? path : "accessory";
        });
    }

    /** After the screen: the name of an empty place under the mouse, plus matching items in the player's inventory. */
    public void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!open || !(slotAt(mouseX, mouseY) instanceof EquipmentSlotView view) || view.hasItem()
                || !screen.getMenu().getCarried().isEmpty() || view.place() == null) return;
        Component slotName = SlotNames.of(view.place().slotId());
        var player = Minecraft.getInstance().player;
        if (player == null) {
            Canvas.of(graphics).tooltip(List.of(slotName), mouseX, mouseY);
            return;
        }
        Inventory inv = player.getInventory();
        Map<Item, Component> matches = new LinkedHashMap<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && view.mayPlace(stack)) {
                matches.putIfAbsent(stack.getItem(), stack.getHoverName());
            }
        }
        if (matches.isEmpty()) {
            Canvas.of(graphics).tooltip(List.of(slotName), mouseX, mouseY);
            return;
        }
        List<Component> lines = new ArrayList<>();
        lines.add(slotName);
        int shown = 0;
        for (Component name : matches.values()) {
            if (shown >= 5) {
                lines.add(Component.literal("+" + (matches.size() - shown) + " more").withStyle(ChatFormatting.DARK_GRAY));
                break;
            }
            lines.add(Component.literal("• ").append(name).withStyle(ChatFormatting.GRAY));
            shown++;
        }
        Canvas.of(graphics).tooltip(lines, mouseX, mouseY);
    }

    // ---- input ----

    private boolean over(double x, double y) {
        return open && x >= left && x < left + width() && y >= top && y < top + HEIGHT;
    }

    /** True if a click on the popover's own background must not reach the screen, which would drop the held item. */
    public boolean swallowsClick(double x, double y) {
        if (!over(x, y)) return false;
        if (global.isMouseOver(x, y) || scrollBar.isMouseOver(x, y) || eyes.stream().anyMatch(eye -> eye.isMouseOver(x, y))) {
            return false;
        }
        return !(slotAt(x, y) instanceof EquipmentSlotView);
    }

    /** True over one of the popover's slots. Vanilla (not Forge's patched copy) counts a click there as outside the screen. */
    public boolean onSlot(double x, double y) {
        return open && slotAt(x, y) instanceof EquipmentSlotView;
    }

    private Slot slotAt(double x, double y) {
        for (Slot slot : screen.getMenu().slots) {
            int sx = screen.leftPos + slot.x;
            int sy = screen.topPos + slot.y;
            if (slot.isActive() && x >= sx && x < sx + 16 && y >= sy && y < sy + 16) return slot;
        }
        return null;
    }

    /** The mouse wheel over the accessory grid. */
    public boolean wheel(double x, double y, double amount) {
        if (!open || scroller.overflow() == 0 || x < left + GRID_X - 2 || x >= left + scrollX() + 4 || y < top + TOP - 2
                || y >= top + TOP + ROWS * ROW + 2) return false;
        scroller.wheel(amount);
        return true;
    }

    // ---- state ----

    private VisualMode mode(BodyPart part) {
        return VisualModeMask.get(link.equipment().get().visualModeMask(), part);
    }

    private static Glyph glyph(VisualMode mode) {
        return switch (mode) {
            case ARMOR -> Glyph.EYE;
            case CLOTHING -> Glyph.MIRROR;
            case HIDDEN -> Glyph.MODE_BLOCKED;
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
        return new int[] {screen.leftPos + slot.x + 8, screen.topPos + slot.y + 8};
    }

    public int left() {
        return left;
    }

    public int scrollRow() {
        return scroller.value() / ROW;
    }

    /** For tests: scrolls the grid by the mouse wheel's amount. */
    public void scrollBy(double amount) {
        scroller.wheel(amount);
    }
}
