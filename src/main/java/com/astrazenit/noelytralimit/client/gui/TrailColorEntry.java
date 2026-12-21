package com.astrazenit.noelytralimit.client.gui;

import com.astrazenit.noelytralimit.TrailColorMode;
import com.astrazenit.noelytralimit.TrailColorSelection;
import me.shedaniel.clothconfig2.gui.entries.TooltipListEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Entrada personalizada de Cloth Config: muestra el nombre, una vista previa del modo/color
 * actual y un botón que abre el selector visual (fijo / arcoíris RGB / degradado).
 */
public class TrailColorEntry extends TooltipListEntry<TrailColorSelection> {
    private static final int BUTTON_WIDTH = 110;
    private static final int SWATCH_SIZE = 20;

    private final TrailColorSelection original;
    private final TrailColorSelection defaultValue;
    private final Button button;
    private TrailColorSelection value;

    public TrailColorEntry(Component fieldName, TrailColorSelection initialValue, TrailColorSelection defaultValue,
                           Consumer<TrailColorSelection> saveConsumer, Component... tooltip) {
        super(fieldName, () -> tooltip.length == 0 ? Optional.empty() : Optional.of(tooltip));
        this.original = safe(initialValue);
        this.value = safe(initialValue);
        this.defaultValue = safe(defaultValue);
        this.saveCallback = saveConsumer;

        this.button = Button.builder(Component.translatable("no-elytra-limit.color_picker.choose_color"), b -> openPicker())
                .bounds(0, 0, BUTTON_WIDTH, 20)
                .build();
    }

    private static TrailColorSelection safe(TrailColorSelection selection) {
        return selection == null ? TrailColorSelection.defaultSelection() : selection;
    }

    private void openPicker() {
        Minecraft.getInstance().setScreen(
                new TrailColorPickerScreen(getConfigScreen(), value, this::setValue)
        );
    }

    public void setValue(TrailColorSelection value) {
        this.value = safe(value);
    }

    @Override
    public TrailColorSelection getValue() {
        return value;
    }

    @Override
    public Optional<TrailColorSelection> getDefaultValue() {
        return Optional.of(defaultValue);
    }

    @Override
    public boolean isEdited() {
        return !value.equals(original);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int index, int y, int x, int entryWidth, int entryHeight,
                                   int mouseX, int mouseY, boolean hovered, float tickDelta) {
        super.extractRenderState(context, index, y, x, entryWidth, entryHeight, mouseX, mouseY, hovered, tickDelta);

        button.active = isEditable();
        button.setX(x + entryWidth - BUTTON_WIDTH);
        button.setY(y);

        Component label = Component.empty()
                .append(getDisplayedFieldName())
                .append(Component.literal(" · "))
                .append(value.mode().getDisplayText());
        context.text(Minecraft.getInstance().font,
                label, x, y + 6, getPreferredTextColor());

        int swatchX = x + entryWidth - BUTTON_WIDTH - SWATCH_SIZE - 8;
        drawSwatch(context, swatchX, y, SWATCH_SIZE, SWATCH_SIZE, value);

        button.extractRenderState(context, mouseX, mouseY, tickDelta);
    }

    private static void drawSwatch(GuiGraphicsExtractor context, int x, int y, int width, int height, TrailColorSelection selection) {
        context.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF000000);
        if (selection.mode() == TrailColorMode.FIXED) {
            context.fill(x, y, x + width, y + height, 0xFF000000 | selection.color());
        } else if (selection.mode() == TrailColorMode.RAINBOW) {
            for (int i = 0; i < width; i++) {
                float hue = (i / (float) Math.max(1, width - 1)) * 360.0f;
                context.fill(x + i, y, x + i + 1, y + height, 0xFF000000 | hsbToRgb(hue));
            }
        } else {
            int[] colors = selection.gradientColorsCopy();
            for (int i = 0; i < width; i++) {
                double t = i / (double) Math.max(1, width - 1);
                context.fill(x + i, y, x + i + 1, y + height, 0xFF000000 | sampleGradient(colors, t));
            }
        }
        context.outline(x, y, width, height, 0xFFFFFFFF);
    }

    private static int sampleGradient(int[] colors, double t) {
        if (colors == null || colors.length == 0) {
            return 0xFFFFFF;
        }
        if (colors.length == 1) {
            return colors[0] & 0xFFFFFF;
        }
        double clamped = Math.max(0.0, Math.min(1.0, t));
        double scaled = clamped * (colors.length - 1);
        int index = (int) Math.floor(scaled);
        if (index >= colors.length - 1) {
            return colors[colors.length - 1] & 0xFFFFFF;
        }
        double f = scaled - index;
        int c0 = colors[index] & 0xFFFFFF;
        int c1 = colors[index + 1] & 0xFFFFFF;
        int r = (int) Math.round(((c0 >> 16) & 0xFF) * (1.0 - f) + ((c1 >> 16) & 0xFF) * f);
        int g = (int) Math.round(((c0 >> 8) & 0xFF) * (1.0 - f) + ((c1 >> 8) & 0xFF) * f);
        int b = (int) Math.round((c0 & 0xFF) * (1.0 - f) + (c1 & 0xFF) * f);
        return (r << 16) | (g << 8) | b;
    }

    private static int hsbToRgb(float hue) {
        float h = ((hue % 360.0f) + 360.0f) % 360.0f / 60.0f;
        float x = 1.0f - Math.abs((h % 2.0f) - 1.0f);
        float r;
        float g;
        float b;
        if (h < 1.0f) {
            r = 1.0f; g = x; b = 0.0f;
        } else if (h < 2.0f) {
            r = x; g = 1.0f; b = 0.0f;
        } else if (h < 3.0f) {
            r = 0.0f; g = 1.0f; b = x;
        } else if (h < 4.0f) {
            r = 0.0f; g = x; b = 1.0f;
        } else if (h < 5.0f) {
            r = x; g = 0.0f; b = 1.0f;
        } else {
            r = 1.0f; g = 0.0f; b = x;
        }
        return (Math.round(r * 255.0f) << 16) | (Math.round(g * 255.0f) << 8) | Math.round(b * 255.0f);
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return List.of(button);
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
        return List.of(button);
    }
}
