package com.astrazenit.noelytralimit;

import net.minecraft.text.Text;

public enum TrailStyle {
    SOLID("no-elytra-limit.trail_style.solid"),
    GLOW("no-elytra-limit.trail_style.glow");

    private final String translationKey;

    TrailStyle(String translationKey) {
        this.translationKey = translationKey;
    }

    public String getTranslationKey() {
        return translationKey;
    }

    public Text getDisplayText() {
        return Text.translatable(translationKey);
    }

    public byte toByte() {
        return (byte) (this == GLOW ? 1 : 0);
    }

    public static TrailStyle fromByte(byte value) {
        return value == 1 ? GLOW : SOLID;
    }

    @Override
    public String toString() {
        return getDisplayText().getString();
    }
}
