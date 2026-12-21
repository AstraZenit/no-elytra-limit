package com.astrazenit.noelytralimit;

import com.astrazenit.noelytralimit.network.PlayerTrailSettingsC2SPayload;
import com.astrazenit.noelytralimit.network.PlayerTrailSettingsS2CPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Guarda en el servidor el color/estilo/degradado de estela de cada jugador y lo difunde al resto.
 */
public final class PlayerTrailSettingsManager {
    public record Settings(int color, byte style, byte colorMode, int[] gradientColors) {
        public Settings {
            color &= 0xFFFFFF;
            gradientColors = TrailColorSelection.normalizeGradientColors(gradientColors);
        }
    }

    private static final Map<UUID, Settings> SETTINGS = new HashMap<>();

    private PlayerTrailSettingsManager() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PlayerTrailSettingsManager::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(PlayerTrailSettingsManager::onPlayerLoggedOut);
    }

    public static void handleTrailSettingsC2S(PlayerTrailSettingsC2SPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        Settings settings = new Settings(
                payload.color() & 0xFFFFFF,
                payload.style(),
                payload.colorMode(),
                payload.gradientColors()
        );
        SETTINGS.put(player.getUUID(), settings);

        broadcast(player.level().getServer(), player.getUUID(), settings);

        // Asegura que el remitente también conozca las estelas del resto
        // y la configuración del servidor aunque el JOIN se haya procesado antes.
        if (player.connection.hasChannel(PlayerTrailSettingsS2CPayload.ID)) {
            for (Map.Entry<UUID, Settings> entry : SETTINGS.entrySet()) {
                if (entry.getKey().equals(player.getUUID())) {
                    continue;
                }
                Settings other = entry.getValue();
                PacketDistributor.sendToPlayer(player, new PlayerTrailSettingsS2CPayload(
                        entry.getKey(), other.color(), other.style(), other.colorMode(), other.gradientColors()));
            }
        }
        ServerConfigManager.sendToPlayer(player);
    }

    private static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer joined)) {
            return;
        }
        if (!joined.connection.hasChannel(PlayerTrailSettingsS2CPayload.ID)) {
            return;
        }
        for (Map.Entry<UUID, Settings> entry : SETTINGS.entrySet()) {
            Settings settings = entry.getValue();
            PacketDistributor.sendToPlayer(joined, new PlayerTrailSettingsS2CPayload(
                    entry.getKey(), settings.color(), settings.style(), settings.colorMode(), settings.gradientColors()));
        }
    }

    private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SETTINGS.remove(player.getUUID());
        }
    }

    private static void broadcast(MinecraftServer server, UUID uuid, Settings settings) {
        PlayerTrailSettingsS2CPayload payload = new PlayerTrailSettingsS2CPayload(
                uuid, settings.color(), settings.style(), settings.colorMode(), settings.gradientColors());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.connection.hasChannel(PlayerTrailSettingsS2CPayload.ID)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    public static void clear() {
        SETTINGS.clear();
    }
}
