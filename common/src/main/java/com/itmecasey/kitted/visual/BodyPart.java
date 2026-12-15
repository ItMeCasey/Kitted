package com.itmecasey.kitted.visual;

/** The four paired armor and clothing rows. The ordinal fixes the bits in the mask: do not reorder. */
public enum BodyPart {
    HEAD("clothing_head"), CHEST("clothing_chest"), LEGS("clothing_legs"), FEET("clothing_feet");

    private final String clothingSlotId;

    BodyPart(String clothingSlotId) {
        this.clothingSlotId = clothingSlotId;
    }

    public String clothingSlotId() {
        return clothingSlotId;
    }
}
