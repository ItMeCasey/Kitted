package com.itmecasey.kitted.client.popover;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.CoreButton;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** A Barely Core button whose face follows changing state: a text label or a glyph. */
final class FaceButton extends CoreButton {
    private final Supplier<Component> label;
    private final Supplier<Glyph> glyph;
    private final BooleanSupplier selected;
    private final Runnable press;

    private FaceButton(int width, int height, Supplier<Component> label, Supplier<Glyph> glyph, BooleanSupplier selected,
            Runnable press) {
        super(0, 0, width, height, Component.empty());
        this.label = label;
        this.glyph = glyph;
        this.selected = selected;
        this.press = press;
    }

    static FaceButton text(int width, int height, Supplier<Component> label, BooleanSupplier selected, Runnable press) {
        return new FaceButton(width, height, label, null, selected, press);
    }

    static FaceButton glyph(int size, Supplier<Glyph> glyph, Runnable press) {
        return new FaceButton(size, size, null, glyph, () -> false, press);
    }

    @Override
    protected void press() {
        press.run();
    }

    @Override
    public Component getMessage() {
        return label == null ? super.getMessage() : label.get();
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        Panels.button(canvas, getX(), getY(), getWidth(), getHeight(), isHoveredOrFocused(), selected.getAsBoolean());
        int color = canvas.color(Theme.Color.TEXT);
        if (glyph != null) {
            canvas.glyphIn(glyph.get(), getX(), getY(), getWidth(), getHeight(), color);
        } else {
            Component text = label.get();
            int x = getX() + (getWidth() - Minecraft.getInstance().font.width(text)) / 2;
            canvas.text(text, x, getY() + (getHeight() - 8) / 2, color);
        }
    }
}
