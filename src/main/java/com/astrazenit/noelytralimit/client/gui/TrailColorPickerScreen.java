package com.astrazenit.noelytralimit.client.gui;

import com.astrazenit.noelytralimit.TrailColorMode;
import com.astrazenit.noelytralimit.TrailColorSelection;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Selector visual de color de estela integrado con:
 * - Color fijo (selector HSV + paleta)
 * - Arcoíris RGB
 * - Degradado personalizado (varias paradas de color interpoladas en RGB)
 */
public class TrailColorPickerScreen extends Screen {
    private static final int[] PRESET_COLORS = {
            0x00FFFF, 0xFF00FF, 0xFF0000, 0x00FF00, 0x0000FF,
            0xFFFF00, 0xFF7F00, 0x8A2BE2, 0xFFFFFF, 0xFF69B4
    };
    private static final int DEFAULT_COLOR = TrailColorSelection.DEFAULT_COLOR;
    private static final int MAX_STOPS = TrailColorSelection.MAX_GRADIENT_COLORS;

    private final Screen parent;
    private final Consumer<TrailColorSelection> onApply;

    private TrailColorMode mode;
    private int fixedColor;
    private final List<Integer> gradientStops = new ArrayList<>();
    private int selectedStop = 0;

    private float hue;
    private float saturation;
    private float brightness;

    private Button fixedModeButton;
    private Button rainbowModeButton;
    private Button gradientModeButton;

    private int svX;
    private int svY;
    private int svSize;
    private int hueX;
    private int hueY;
    private int hueWidth;
    private int hueHeight;
    private int previewX;
    private int previewY;
    private int previewSize;
    private int presetX;
    private int presetY;
    private int presetSize;
    private int stopsY;
    private int stopSize;
    private int buttonsY;

    private DragTarget dragTarget = DragTarget.NONE;

    private enum DragTarget {
        NONE, SV, HUE
    }

    public TrailColorPickerScreen(Screen parent, TrailColorSelection initial, Consumer<TrailColorSelection> onApply) {
        super(Component.translatable("no-elytra-limit.color_picker.title"));
        this.parent = parent;
        this.onApply = onApply;

        TrailColorSelection selection = initial == null ? TrailColorSelection.defaultSelection() : initial;
        this.mode = selection.mode();
        this.fixedColor = selection.color() & 0xFFFFFF;
        this.gradientStops.clear();
        for (int color : selection.gradientColorsCopy()) {
            this.gradientStops.add(color & 0xFFFFFF);
        }
        if (this.gradientStops.size() < 2) {
            this.gradientStops.clear();
            for (int color : TrailColorSelection.defaultGradientColors()) {
                this.gradientStops.add(color);
            }
        }
        this.selectedStop = 0;
        loadHsbFromEditingColor();
    }

    private int getEditingColor() {
        if (mode == TrailColorMode.GRADIENT && !gradientStops.isEmpty()) {
            return gradientStops.get(Math.min(selectedStop, gradientStops.size() - 1));
        }
        return fixedColor;
    }

    private void loadHsbFromEditingColor() {
        float[] hsb = rgbToHsb(getEditingColor());
        hue = hsb[0];
        saturation = hsb[1];
        brightness = hsb[2];
    }

    private void updateEditingColorFromHsb() {
        int rgb = hsbToRgb(hue, saturation, brightness);
        if (mode == TrailColorMode.GRADIENT && !gradientStops.isEmpty()) {
            gradientStops.set(Math.min(selectedStop, gradientStops.size() - 1), rgb);
        } else if (mode == TrailColorMode.FIXED) {
            fixedColor = rgb;
        }
    }

    private void setEditingColor(int rgb) {
        rgb &= 0xFFFFFF;
        if (mode == TrailColorMode.GRADIENT && !gradientStops.isEmpty()) {
            gradientStops.set(Math.min(selectedStop, gradientStops.size() - 1), rgb);
        } else if (mode == TrailColorMode.FIXED) {
            fixedColor = rgb;
        }
        float[] hsb = rgbToHsb(rgb);
        hue = hsb[0];
        saturation = hsb[1];
        brightness = hsb[2];
    }

    private void changeMode(TrailColorMode newMode) {
        if (this.mode == newMode) {
            return;
        }
        this.mode = newMode;
        if (newMode == TrailColorMode.GRADIENT) {
            selectedStop = Math.min(selectedStop, gradientStops.size() - 1);
            loadHsbFromEditingColor();
        } else if (newMode == TrailColorMode.FIXED) {
            loadHsbFromEditingColor();
        }
        updateModeButtonLabels();
    }

    private static Component modeLabel(TrailColorMode colorMode, TrailColorMode activeMode) {
        if (colorMode == activeMode) {
            return Component.translatable("no-elytra-limit.color_picker.mode_active", colorMode.getDisplayText());
        }
        return colorMode.getDisplayText();
    }

    private void updateModeButtonLabels() {
        if (fixedModeButton != null) {
            fixedModeButton.setMessage(modeLabel(TrailColorMode.FIXED, mode));
        }
        if (rainbowModeButton != null) {
            rainbowModeButton.setMessage(modeLabel(TrailColorMode.RAINBOW, mode));
        }
        if (gradientModeButton != null) {
            gradientModeButton.setMessage(modeLabel(TrailColorMode.GRADIENT, mode));
        }
    }

    @Override
    protected void init() {
        int modeButtonWidth = 96;
        int modeGap = 6;
        int modeTotal = modeButtonWidth * 3 + modeGap * 2;
        int modeX = width / 2 - modeTotal / 2;
        int modeY = 18;

        fixedModeButton = addRenderableWidget(Button.builder(TrailColorMode.FIXED.getDisplayText(), b -> changeMode(TrailColorMode.FIXED))
                .bounds(modeX, modeY, modeButtonWidth, 16).build());
        rainbowModeButton = addRenderableWidget(Button.builder(TrailColorMode.RAINBOW.getDisplayText(), b -> changeMode(TrailColorMode.RAINBOW))
                .bounds(modeX + modeButtonWidth + modeGap, modeY, modeButtonWidth, 16).build());
        gradientModeButton = addRenderableWidget(Button.builder(TrailColorMode.GRADIENT.getDisplayText(), b -> changeMode(TrailColorMode.GRADIENT))
                .bounds(modeX + (modeButtonWidth + modeGap) * 2, modeY, modeButtonWidth, 16).build());
        updateModeButtonLabels();

        svSize = 78;
        int totalWidth = svSize + 16 + 58;
        svX = width / 2 - totalWidth / 2;
        svY = 42;

        hueX = svX;
        hueY = svY + svSize + 6;
        hueWidth = svSize;
        hueHeight = 10;

        previewSize = 58;
        previewX = svX + svSize + 16;
        previewY = svY;

        presetSize = 14;
        int presetGap = 3;
        int presetsWidth = PRESET_COLORS.length * presetSize + (PRESET_COLORS.length - 1) * presetGap;
        presetX = width / 2 - presetsWidth / 2;
        presetY = hueY + hueHeight + 8;

        stopSize = 16;
        stopsY = presetY + presetSize + 5;
        buttonsY = Math.max(190, Math.min(height - 24, stopsY + stopSize + 10));

        int actionButtonWidth = 100;
        int actionGap = 8;
        int actionsTotal = actionButtonWidth * 3 + actionGap * 2;
        int actionsX = width / 2 - actionsTotal / 2;

        addRenderableWidget(Button.builder(Component.translatable("no-elytra-limit.color_picker.apply"), button -> {
            onApply.accept(new TrailColorSelection(mode, fixedColor, gradientStopsToArray()));
            onClose();
        }).bounds(actionsX, buttonsY, actionButtonWidth, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("no-elytra-limit.color_picker.cancel"), button -> onClose())
                .bounds(actionsX + actionButtonWidth + actionGap, buttonsY, actionButtonWidth, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("no-elytra-limit.color_picker.reset"), button -> resetDefaults())
                .bounds(actionsX + (actionButtonWidth + actionGap) * 2, buttonsY, actionButtonWidth, 20).build());
    }

    private void resetDefaults() {
        mode = TrailColorMode.FIXED;
        fixedColor = DEFAULT_COLOR;
        gradientStops.clear();
        for (int color : TrailColorSelection.defaultGradientColors()) {
            gradientStops.add(color);
        }
        selectedStop = 0;
        loadHsbFromEditingColor();
        updateModeButtonLabels();
    }

    private int[] gradientStopsToArray() {
        int[] result = new int[gradientStops.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = gradientStops.get(i) & 0xFFFFFF;
        }
        return TrailColorSelection.normalizeGradientColors(result);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        super.extractRenderState(context);

        int mouseX = context.mouseX();
        int mouseY = context.mouseY();

        context.centeredText(font, title, width / 2, 5, 0xFFFFFFFF);

        if (mode == TrailColorMode.RAINBOW) {
            drawPreview(context);
            context.centeredText(font,
                    Component.translatable("no-elytra-limit.color_picker.rainbow_info"),
                    width / 2, svY + svSize / 2, 0xFFFFFFFF);
            return;
        }

        drawSvSquare(context);
        drawHueBar(context);
        drawPreview(context);
        drawPresets(context, mouseX, mouseY);

        if (mode == TrailColorMode.GRADIENT) {
            drawGradientStops(context, mouseX, mouseY);
        }
    }

    private void drawSvSquare(GuiGraphicsExtractor context) {
        int hueColor = hsbToRgb(hue, 1.0f, 1.0f);
        context.fill(svX - 1, svY - 1, svX + svSize + 1, svY + svSize + 1, 0xFF000000);
        context.fill(svX, svY, svX + svSize, svY + svSize, 0xFF000000 | hueColor);

        for (int i = 0; i < svSize; i++) {
            float t = i / (float) Math.max(1, svSize - 1);
            int alpha = Math.round(255.0f * (1.0f - t));
            context.fill(svX + i, svY, svX + i + 1, svY + svSize, (alpha << 24) | 0xFFFFFF);
        }

        context.fillGradient(svX, svY, svX + svSize, svY + svSize, 0x00000000, 0xFF000000);

        int markerX = svX + Math.round(saturation * (svSize - 1));
        int markerY = svY + Math.round((1.0f - brightness) * (svSize - 1));
        context.outline(markerX - 3, markerY - 3, 7, 7, 0xFF000000);
        context.outline(markerX - 2, markerY - 2, 5, 5, 0xFFFFFFFF);
    }

    private void drawHueBar(GuiGraphicsExtractor context) {
        context.fill(hueX - 1, hueY - 1, hueX + hueWidth + 1, hueY + hueHeight + 1, 0xFF000000);
        for (int i = 0; i < hueWidth; i++) {
            float h = (i / (float) Math.max(1, hueWidth - 1)) * 360.0f;
            context.fill(hueX + i, hueY, hueX + i + 1, hueY + hueHeight, 0xFF000000 | hsbToRgb(h, 1.0f, 1.0f));
        }
        int markerX = hueX + Math.round((hue / 360.0f) * (hueWidth - 1));
        context.outline(markerX - 2, hueY - 3, 5, hueHeight + 6, 0xFFFFFFFF);
    }

    private void drawPreview(GuiGraphicsExtractor context) {
        context.fill(previewX - 1, previewY - 1, previewX + previewSize + 1, previewY + previewSize + 1, 0xFF000000);

        if (mode == TrailColorMode.FIXED) {
            context.fill(previewX, previewY, previewX + previewSize, previewY + previewSize, 0xFF000000 | fixedColor);
        } else if (mode == TrailColorMode.RAINBOW) {
            for (int x = 0; x < previewSize; x++) {
                float h = (x / (float) Math.max(1, previewSize - 1)) * 360.0f;
                context.fill(previewX + x, previewY, previewX + x + 1, previewY + previewSize,
                        0xFF000000 | hsbToRgb(h, 1.0f, 1.0f));
            }
        } else {
            for (int x = 0; x < previewSize; x++) {
                double t = x / (double) Math.max(1, previewSize - 1);
                context.fill(previewX + x, previewY, previewX + x + 1, previewY + previewSize,
                        0xFF000000 | sampleGradient(gradientStops, t));
            }
        }
        context.outline(previewX, previewY, previewSize, previewSize, 0xFFFFFFFF);

        String label = switch (mode) {
            case FIXED -> String.format("#%06X", fixedColor);
            case RAINBOW -> "RGB";
            case GRADIENT -> String.format("#%06X", getEditingColor());
        };
        context.text(font, label, previewX, previewY + previewSize + 5, 0xFFFFFFFF);
    }

    private void drawPresets(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        int spacing = 3;
        for (int i = 0; i < PRESET_COLORS.length; i++) {
            int x = presetX + i * (presetSize + spacing);
            context.fill(x, presetY, x + presetSize, presetY + presetSize, 0xFF000000 | PRESET_COLORS[i]);
            boolean hovered = mouseX >= x && mouseX < x + presetSize && mouseY >= presetY && mouseY < presetY + presetSize;
            context.outline(x, presetY, presetSize, presetSize, hovered ? 0xFFFFFFFF : 0xFF555555);
        }
    }

    private int getStopsBaseX() {
        int gap = 4;
        int count = gradientStops.size();
        int total = count * stopSize + (count + 1) * gap + 2 * stopSize;
        return width / 2 - total / 2;
    }

    private int getAddStopX() {
        int gap = 4;
        return getStopsBaseX() + gradientStops.size() * (stopSize + gap);
    }

    private int getRemoveStopX() {
        return getAddStopX() + stopSize + 4;
    }

    private void drawGradientStops(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        int gap = 4;
        int baseX = getStopsBaseX();

        for (int i = 0; i < gradientStops.size(); i++) {
            int x = baseX + i * (stopSize + gap);
            context.fill(x, stopsY, x + stopSize, stopsY + stopSize, 0xFF000000 | gradientStops.get(i));
            int border = i == selectedStop ? 0xFFFFFFFF : 0xFF666666;
            context.outline(x, stopsY, stopSize, stopSize, border);
        }

        int addX = getAddStopX();
        int removeX = getRemoveStopX();
        boolean canAdd = gradientStops.size() < MAX_STOPS;
        boolean canRemove = gradientStops.size() > 2;

        drawSmallControl(context, addX, stopsY, "+", canAdd, mouseX, mouseY);
        drawSmallControl(context, removeX, stopsY, "-", canRemove, mouseX, mouseY);
    }

    private void drawSmallControl(GuiGraphicsExtractor context, int x, int y, String symbol,
                                  boolean enabled, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + stopSize && mouseY >= y && mouseY < y + stopSize;
        context.fill(x, y, x + stopSize, y + stopSize, enabled ? 0xFF333333 : 0xFF1A1A1A);
        context.outline(x, y, stopSize, stopSize, hovered && enabled ? 0xFFFFFFFF : 0xFF666666);
        int textColor = enabled ? 0xFFFFFFFF : 0xFF777777;
        context.centeredText(font, symbol, x + stopSize / 2, y + 4, textColor);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.isLeftMouse()) {
            if (mode != TrailColorMode.RAINBOW) {
                if (isInside(mouseX, mouseY, svX, svY, svSize, svSize)) {
                    dragTarget = DragTarget.SV;
                    updateFromSv(mouseX, mouseY);
                    return true;
                }
                if (isInside(mouseX, mouseY, hueX, hueY, hueWidth, hueHeight)) {
                    dragTarget = DragTarget.HUE;
                    updateFromHue(mouseX);
                    return true;
                }
                int spacing = 3;
                for (int i = 0; i < PRESET_COLORS.length; i++) {
                    int x = presetX + i * (presetSize + spacing);
                    if (isInside(mouseX, mouseY, x, presetY, presetSize, presetSize)) {
                        setEditingColor(PRESET_COLORS[i]);
                        return true;
                    }
                }
            }

            if (mode == TrailColorMode.GRADIENT) {
                int gap = 4;
                int baseX = getStopsBaseX();
                for (int i = 0; i < gradientStops.size(); i++) {
                    int x = baseX + i * (stopSize + gap);
                    if (isInside(mouseX, mouseY, x, stopsY, stopSize, stopSize)) {
                        selectedStop = i;
                        loadHsbFromEditingColor();
                        return true;
                    }
                }
                if (gradientStops.size() < MAX_STOPS
                        && isInside(mouseX, mouseY, getAddStopX(), stopsY, stopSize, stopSize)) {
                    int sourceIndex = Math.min(selectedStop, gradientStops.size() - 1);
                    int insertIndex = sourceIndex + 1;
                    gradientStops.add(insertIndex, gradientStops.get(sourceIndex));
                    selectedStop = insertIndex;
                    loadHsbFromEditingColor();
                    return true;
                }
                if (gradientStops.size() > 2
                        && isInside(mouseX, mouseY, getRemoveStopX(), stopsY, stopSize, stopSize)) {
                    gradientStops.remove(Math.min(selectedStop, gradientStops.size() - 1));
                    selectedStop = Math.min(selectedStop, gradientStops.size() - 1);
                    loadHsbFromEditingColor();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.isLeftMouse() && mode != TrailColorMode.RAINBOW) {
            if (dragTarget == DragTarget.SV) {
                updateFromSv(mouseX, mouseY);
                return true;
            }
            if (dragTarget == DragTarget.HUE) {
                updateFromHue(mouseX);
                return true;
            }
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragTarget = DragTarget.NONE;
        return super.mouseReleased(event);
    }

    private void updateFromSv(double mouseX, double mouseY) {
        saturation = clamp01((float) ((mouseX - svX) / Math.max(1, svSize - 1)));
        brightness = 1.0f - clamp01((float) ((mouseY - svY) / Math.max(1, svSize - 1)));
        updateEditingColorFromHsb();
    }

    private void updateFromHue(double mouseX) {
        hue = clamp01((float) ((mouseX - hueX) / Math.max(1, hueWidth - 1))) * 360.0f;
        if (hue >= 360.0f) {
            hue = 0.0f;
        }
        updateEditingColorFromHsb();
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private static float clamp01(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreenAndShow(parent);
        }
    }

    private static int sampleGradient(List<Integer> colors, double t) {
        if (colors.isEmpty()) {
            return 0xFFFFFF;
        }
        if (colors.size() == 1) {
            return colors.get(0) & 0xFFFFFF;
        }
        double clamped = Math.max(0.0, Math.min(1.0, t));
        double scaled = clamped * (colors.size() - 1);
        int index = (int) Math.floor(scaled);
        if (index >= colors.size() - 1) {
            return colors.get(colors.size() - 1) & 0xFFFFFF;
        }
        double f = scaled - index;
        int c0 = colors.get(index) & 0xFFFFFF;
        int c1 = colors.get(index + 1) & 0xFFFFFF;
        int r = (int) Math.round(((c0 >> 16) & 0xFF) * (1.0 - f) + ((c1 >> 16) & 0xFF) * f);
        int g = (int) Math.round(((c0 >> 8) & 0xFF) * (1.0 - f) + ((c1 >> 8) & 0xFF) * f);
        int b = (int) Math.round((c0 & 0xFF) * (1.0 - f) + (c1 & 0xFF) * f);
        return (r << 16) | (g << 8) | b;
    }

    private static float[] rgbToHsb(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255.0f;
        float g = ((rgb >> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;

        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;

        float h = 0.0f;
        if (delta > 1.0E-6f) {
            if (max == r) {
                h = ((g - b) / delta) % 6.0f;
            } else if (max == g) {
                h = ((b - r) / delta) + 2.0f;
            } else {
                h = ((r - g) / delta) + 4.0f;
            }
            h /= 6.0f;
            if (h < 0.0f) {
                h += 1.0f;
            }
        }
        float s = max <= 1.0E-6f ? 0.0f : delta / max;
        return new float[]{h * 360.0f, s, max};
    }

    private static int hsbToRgb(float hue, float saturation, float brightness) {
        float h = ((hue % 360.0f) + 360.0f) % 360.0f / 60.0f;
        float c = brightness * saturation;
        float x = c * (1.0f - Math.abs((h % 2.0f) - 1.0f));
        float m = brightness - c;

        float r;
        float g;
        float b;
        if (h < 1.0f) {
            r = c; g = x; b = 0.0f;
        } else if (h < 2.0f) {
            r = x; g = c; b = 0.0f;
        } else if (h < 3.0f) {
            r = 0.0f; g = c; b = x;
        } else if (h < 4.0f) {
            r = 0.0f; g = x; b = c;
        } else if (h < 5.0f) {
            r = x; g = 0.0f; b = c;
        } else {
            r = c; g = 0.0f; b = x;
        }

        int red = Math.round((r + m) * 255.0f);
        int green = Math.round((g + m) * 255.0f);
        int blue = Math.round((b + m) * 255.0f);
        return (red << 16) | (green << 8) | blue;
    }
}
