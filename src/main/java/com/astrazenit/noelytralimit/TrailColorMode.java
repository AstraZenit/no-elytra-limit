package com.astrazenit.noelytralimit;

import net.minecraft.network.chat.Component;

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

    public Component getDisplayText() {
        return Component.translatable(translationKey);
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
