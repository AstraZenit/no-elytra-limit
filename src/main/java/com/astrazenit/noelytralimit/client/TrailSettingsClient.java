package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.NoElytraLimit;
import com.astrazenit.noelytralimit.PlayerTrailSettingsManager;
import com.astrazenit.noelytralimit.TrailColorMode;
import com.astrazenit.noelytralimit.TrailColorSelection;
import com.astrazenit.noelytralimit.TrailStyle;
import com.astrazenit.noelytralimit.network.PlayerTrailSettingsC2SPayload;
import com.astrazenit.noelytralimit.network.PlayerTrailSettingsS2CPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * En el cliente: envía al servidor la configuración de color/estilo propia cuando cambia
 * y guarda la configuración recibida de los demás jugadores.
 */
public final class TrailSettingsClient {
    private static final Map<UUID, PlayerTrailSettingsManager.Settings> REMOTE_SETTINGS = new HashMap<>();

    private static boolean sent = false;
    private static int lastColor = 0;
    private static byte lastStyle = 0;
    private static byte lastColorMode = 0;
    private static int[] lastGradientColors = TrailColorSelection.defaultGradientColors();

    private TrailSettingsClient() {
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.getNetworkHandler() == null) {
            sent = false;
            return;
        }

        int color = NoElytraLimit.TRAIL_COLOR & 0xFFFFFF;
        byte style = NoElytraLimit.TRAIL_STYLE.toByte();
        byte colorMode = NoElytraLimit.TRAIL_COLOR_MODE.toByte();
        int[] gradientColors = TrailColorSelection.normalizeGradientColors(NoElytraLimit.TRAIL_GRADIENT_COLORS);

        if (!sent || color != lastColor || style != lastStyle || colorMode != lastColorMode
                || !Arrays.equals(gradientColors, lastGradientColors)) {
            if (ClientPlayNetworking.canSend(PlayerTrailSettingsC2SPayload.ID)) {
                ClientPlayNetworking.send(new PlayerTrailSettingsC2SPayload(color, style, colorMode, gradientColors));
                lastColor = color;
                lastStyle = style;
                lastColorMode = colorMode;
                lastGradientColors = gradientColors;
                sent = true;
            }
        }
    }

    public static void handleS2C(PlayerTrailSettingsS2CPayload payload) {
        REMOTE_SETTINGS.put(payload.playerUuid(), new PlayerTrailSettingsManager.Settings(
                payload.color() & 0xFFFFFF,
                payload.style(),
                payload.colorMode(),
                payload.gradientColors()
        ));
    }

    public static int getColor(UUID playerId) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && playerId.equals(client.player.getUuid())) {
            return NoElytraLimit.TRAIL_COLOR & 0xFFFFFF;
        }
        PlayerTrailSettingsManager.Settings settings = REMOTE_SETTINGS.get(playerId);
        return settings != null ? settings.color() : TrailColorSelection.DEFAULT_COLOR;
    }

    public static TrailStyle getStyle(UUID playerId) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && playerId.equals(client.player.getUuid())) {
            return NoElytraLimit.TRAIL_STYLE;
        }
        PlayerTrailSettingsManager.Settings settings = REMOTE_SETTINGS.get(playerId);
        return settings != null ? TrailStyle.fromByte(settings.style()) : TrailStyle.SOLID;
    }

    public static TrailColorMode getColorMode(UUID playerId) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && playerId.equals(client.player.getUuid())) {
            return NoElytraLimit.TRAIL_COLOR_MODE;
        }
        PlayerTrailSettingsManager.Settings settings = REMOTE_SETTINGS.get(playerId);
        return settings != null ? TrailColorMode.fromByte(settings.colorMode()) : TrailColorMode.FIXED;
    }

    public static int[] getGradientColors(UUID playerId) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && playerId.equals(client.player.getUuid())) {
            return TrailColorSelection.normalizeGradientColors(NoElytraLimit.TRAIL_GRADIENT_COLORS);
        }
        PlayerTrailSettingsManager.Settings settings = REMOTE_SETTINGS.get(playerId);
        return settings != null
                ? TrailColorSelection.normalizeGradientColors(settings.gradientColors())
                : TrailColorSelection.defaultGradientColors();
    }

    public static void clear() {
        REMOTE_SETTINGS.clear();
        sent = false;
    }
}
