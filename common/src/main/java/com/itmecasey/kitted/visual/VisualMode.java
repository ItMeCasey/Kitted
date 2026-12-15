package com.itmecasey.kitted.visual;

/** What one body part shows. The ordinal is the stored value: do not reorder. */
public enum VisualMode {
    ARMOR, CLOTHING, HIDDEN;

    /** The eye button's cycle. */
    public VisualMode next() {
        return switch (this) {
            case ARMOR -> CLOTHING;
            case CLOTHING -> HIDDEN;
            case HIDDEN -> ARMOR;
        };
    }
}
