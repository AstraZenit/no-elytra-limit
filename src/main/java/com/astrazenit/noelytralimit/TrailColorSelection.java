package com.astrazenit.noelytralimit;

import java.util.Arrays;

/**
 * Selección de color de estela: color fijo, arcoíris RGB o degradado personalizado
 * con una lista de colores (paradas) que se recorren interpolando directamente en RGB.
 */
public record TrailColorSelection(TrailColorMode mode, int color, int[] gradientColors) {
    public static final int DEFAULT_COLOR = 0x00FFFF;
    public static final int MAX_GRADIENT_COLORS = 8;
    private static final int[] DEFAULT_GRADIENT = {0x0000FF, 0xFF0000};

    public TrailColorSelection {
        mode = mode == null ? TrailColorMode.FIXED : mode;
        color &= 0xFFFFFF;
        gradientColors = normalizeGradientColors(gradientColors);
    }

    public static TrailColorSelection defaultSelection() {
        return new TrailColorSelection(TrailColorMode.FIXED, DEFAULT_COLOR, defaultGradientColors());
    }

    public static int[] defaultGradientColors() {
        return DEFAULT_GRADIENT.clone();
    }

    /**
     * Normaliza una lista de colores a 2..8 paradas RGB válidas.
     */
    public static int[] normalizeGradientColors(int[] colors) {
        if (colors == null || colors.length < 2) {
            return DEFAULT_GRADIENT.clone();
        }
        int length = Math.min(colors.length, MAX_GRADIENT_COLORS);
        int[] result = new int[length];
        boolean hasDifference = false;
        for (int i = 0; i < length; i++) {
            result[i] = colors[i] & 0xFFFFFF;
            if (i > 0 && result[i] != result[0]) {
                hasDifference = true;
            }
        }
        if (!hasDifference && length == 2) {
            return DEFAULT_GRADIENT.clone();
        }
        return result;
    }

    public int[] gradientColorsCopy() {
        return gradientColors.clone();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TrailColorSelection other)) return false;
        return mode == other.mode && color == other.color && Arrays.equals(gradientColors, other.gradientColors);
    }

    @Override
    public int hashCode() {
        int result = mode.hashCode();
        result = 31 * result + color;
        result = 31 * result + Arrays.hashCode(gradientColors);
        return result;
    }
}
