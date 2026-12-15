package com.itmecasey.kitted.visual;

/** The four paired armor and clothing rows. The ordinal fixes the bits in the mask: do not reorder. */
public enum BodyPart {
    HEAD("kitted:clothing_head"), CHEST("kitted:clothing_chest"), LEGS("kitted:clothing_legs"), FEET("kitted:clothing_feet");

    private final String clothingSlotId;

    BodyPart(String clothingSlotId) {
        this.clothingSlotId = clothingSlotId;
    }

    public String clothingSlotId() {
        return clothingSlotId;
    }
}
