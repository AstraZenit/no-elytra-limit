package com.astrazenit.noelytralimit;

import com.astrazenit.noelytralimit.network.PlayerTrailSettingsC2SPayload;
import com.astrazenit.noelytralimit.network.PlayerTrailSettingsS2CPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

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
        PayloadTypeRegistry.playC2S().register(PlayerTrailSettingsC2SPayload.ID, PlayerTrailSettingsC2SPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(PlayerTrailSettingsS2CPayload.ID, PlayerTrailSettingsS2CPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(PlayerTrailSettingsC2SPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                Settings settings = new Settings(
                        payload.color() & 0xFFFFFF,
                        payload.style(),
                        payload.colorMode(),
                        payload.gradientColors()
                );
                SETTINGS.put(player.getUuid(), settings);

                broadcast(context.server(), player.getUuid(), settings);

                // Asegura que el remitente también conozca las estelas del resto
                // y la configuración del servidor aunque el JOIN se haya procesado antes.
                if (ServerPlayNetworking.canSend(player, PlayerTrailSettingsS2CPayload.ID)) {
                    for (Map.Entry<UUID, Settings> entry : SETTINGS.entrySet()) {
                        if (entry.getKey().equals(player.getUuid())) {
                            continue;
                        }
                        Settings other = entry.getValue();
                        ServerPlayNetworking.send(player, new PlayerTrailSettingsS2CPayload(
                                entry.getKey(), other.color(), other.style(), other.colorMode(), other.gradientColors()));
                    }
                }
                ServerConfigManager.sendToPlayer(player);
            });
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity joined = handler.player;
            if (!ServerPlayNetworking.canSend(joined, PlayerTrailSettingsS2CPayload.ID)) {
                return;
            }
            for (Map.Entry<UUID, Settings> entry : SETTINGS.entrySet()) {
                Settings settings = entry.getValue();
                ServerPlayNetworking.send(joined, new PlayerTrailSettingsS2CPayload(
                        entry.getKey(), settings.color(), settings.style(), settings.colorMode(), settings.gradientColors()));
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                SETTINGS.remove(handler.player.getUuid()));
    }

    private static void broadcast(MinecraftServer server, UUID uuid, Settings settings) {
        PlayerTrailSettingsS2CPayload payload = new PlayerTrailSettingsS2CPayload(
                uuid, settings.color(), settings.style(), settings.colorMode(), settings.gradientColors());
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (ServerPlayNetworking.canSend(player, PlayerTrailSettingsS2CPayload.ID)) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }

    public static void clear() {
        SETTINGS.clear();
    }
}
