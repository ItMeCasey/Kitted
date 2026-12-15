package com.itmecasey.kitted.visual;

/** What the renderer draws for one body part. */
public enum Shown {
    ARMOR, CLOTHING, NOTHING;

    /**
     * @param hasClothing     the clothing place of this part holds something
     * @param emptyShowsArmor what an empty clothing place shows in clothing mode: the armor, or the bare skin
     */
    public static Shown of(VisualMode mode, boolean hasClothing, boolean emptyShowsArmor) {
        return switch (mode) {
            case ARMOR -> ARMOR;
            case HIDDEN -> NOTHING;
            case CLOTHING -> hasClothing ? CLOTHING : emptyShowsArmor ? ARMOR : NOTHING;
        };
    }
}
