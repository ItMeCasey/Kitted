package com.itmecasey.kitted.visual;

/**
 * The player's {@code visualModeMask}: two bits per {@link BodyPart}, so it fits in one byte. 0 means all armor, which
 * is the vanilla look. The unused value 3 reads as armor.
 */
public final class VisualModeMask {
    public static final int DEFAULT = 0;

    private static final int BITS = 2;
    private static final int PART_MASK = 0b11;
    private static final VisualMode[] MODES = VisualMode.values();

    private VisualModeMask() {
    }

    public static VisualMode get(int mask, BodyPart part) {
        int value = (mask >>> shift(part)) & PART_MASK;
        return value < MODES.length ? MODES[value] : VisualMode.ARMOR;
    }

    public static int with(int mask, BodyPart part, VisualMode mode) {
        return (mask & ~(PART_MASK << shift(part))) | (mode.ordinal() << shift(part));
    }

    public static int cycle(int mask, BodyPart part) {
        return with(mask, part, get(mask, part).next());
    }

    /** CLOTHING when at least one part is shown and every shown part shows clothing, else ARMOR. */
    public static VisualMode global(int mask) {
        boolean clothing = false;
        for (BodyPart part : BodyPart.values()) {
            VisualMode mode = get(mask, part);
            if (mode == VisualMode.ARMOR) return VisualMode.ARMOR;
            clothing |= mode == VisualMode.CLOTHING;
        }
        return clothing ? VisualMode.CLOTHING : VisualMode.ARMOR;
    }

    /** The global button: switches every shown part between armor and clothing. Hidden parts stay hidden. */
    public static int toggleGlobal(int mask) {
        VisualMode target = global(mask) == VisualMode.ARMOR ? VisualMode.CLOTHING : VisualMode.ARMOR;
        for (BodyPart part : BodyPart.values()) {
            if (get(mask, part) != VisualMode.HIDDEN) mask = with(mask, part, target);
        }
        return mask;
    }

    /** Cleans a value from a save file or a packet. */
    public static int sanitize(int mask) {
        int clean = DEFAULT;
        for (BodyPart part : BodyPart.values()) clean = with(clean, part, get(mask, part));
        return clean;
    }

    private static int shift(BodyPart part) {
        return part.ordinal() * BITS;
    }
}
