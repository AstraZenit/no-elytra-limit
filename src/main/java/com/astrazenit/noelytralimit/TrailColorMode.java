package com.astrazenit.noelytralimit;

import net.minecraft.text.Text;

public enum TrailColorMode {
    FIXED("no-elytra-limit.color_mode.fixed"),
    RAINBOW("no-elytra-limit.color_mode.rainbow"),
    GRADIENT("no-elytra-limit.color_mode.gradient");

    private final String translationKey;

    TrailColorMode(String translationKey) {
        this.translationKey = translationKey;
    }

    public String getTranslationKey() {
        return translationKey;
    }

    public Text getDisplayText() {
        return Text.translatable(translationKey);
    }

    public byte toByte() {
        return switch (this) {
            case RAINBOW -> 1;
            case GRADIENT -> 2;
            default -> 0;
        };
    }

    public static TrailColorMode fromByte(byte value) {
        return switch (value) {
            case 1 -> RAINBOW;
            case 2 -> GRADIENT;
            default -> FIXED;
        };
    }

    @Override
    public String toString() {
        return getDisplayText().getString();
    }
}
