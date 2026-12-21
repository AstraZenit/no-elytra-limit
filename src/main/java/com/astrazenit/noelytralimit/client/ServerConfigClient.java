package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.NoElytraLimit;
import com.astrazenit.noelytralimit.network.ServerConfigS2CPayload;
import net.minecraft.client.MinecraftClient;

/**
 * En el cliente guarda la configuración recibida del servidor, la aplica a los
 * valores activos y recuerda los valores locales para restaurarlos al desconectar.
 */
public final class ServerConfigClient {
    private static boolean active = false;

    private static double localMaxSpeed;
    private static double localRocketMultiplier;
    private static double localTrailDuration;
    private static double localOthersTrailDuration;
    private static boolean localSonicBoomEnabled;
    private static boolean localTrailsEnabled;
    private static boolean localDopplerEnabled;
    private static boolean localSpeedAudioEnabled;

    private static double serverTrailDuration = 1.5;

    private ServerConfigClient() {
    }

    public static void handleS2C(ServerConfigS2CPayload payload) {
        // El host de un mundo singleplayer/LAN usa su propia configuración local:
        // no se le bloquea ni se le sobrescribe con el paquete del servidor integrado.
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.isIntegratedServerRunning()) {
            return;
        }

        if (!active) {
            localMaxSpeed = NoElytraLimit.MAX_SPEED;
            localRocketMultiplier = NoElytraLimit.ROCKET_MULTIPLIER;
            localTrailDuration = NoElytraLimit.TRAIL_DURATION;
            localOthersTrailDuration = NoElytraLimit.OTHERS_TRAIL_DURATION;
            localSonicBoomEnabled = NoElytraLimit.SONIC_BOOM_ENABLED;
            localTrailsEnabled = NoElytraLimit.TRAILS_ENABLED;
            localDopplerEnabled = NoElytraLimit.DOPPLER_ENABLED;
            localSpeedAudioEnabled = NoElytraLimit.SPEED_AUDIO_ENABLED;
            active = true;
        }

        serverTrailDuration = payload.trailDuration();

        NoElytraLimit.MAX_SPEED = payload.maxSpeed();
        NoElytraLimit.ROCKET_MULTIPLIER = payload.rocketMultiplier();
        NoElytraLimit.TRAIL_DURATION = payload.trailDuration();
        NoElytraLimit.OTHERS_TRAIL_DURATION = serverTrailDuration >= 0.0
                ? Math.min(localOthersTrailDuration, serverTrailDuration)
                : localOthersTrailDuration;
        NoElytraLimit.TRAILS_ENABLED = payload.trailsEnabled();
        NoElytraLimit.SONIC_BOOM_ENABLED = payload.sonicBoomEnabled();
        NoElytraLimit.DOPPLER_ENABLED = payload.dopplerEnabled();
        NoElytraLimit.SPEED_AUDIO_ENABLED = payload.speedAudioEnabled();
    }

    public static void reset() {
        if (!active) {
            return;
        }
        NoElytraLimit.MAX_SPEED = localMaxSpeed;
        NoElytraLimit.ROCKET_MULTIPLIER = localRocketMultiplier;
        NoElytraLimit.TRAIL_DURATION = localTrailDuration;
        NoElytraLimit.OTHERS_TRAIL_DURATION = localOthersTrailDuration;
        NoElytraLimit.SONIC_BOOM_ENABLED = localSonicBoomEnabled;
        NoElytraLimit.TRAILS_ENABLED = localTrailsEnabled;
        NoElytraLimit.DOPPLER_ENABLED = localDopplerEnabled;
        NoElytraLimit.SPEED_AUDIO_ENABLED = localSpeedAudioEnabled;
        active = false;
    }

    public static boolean isActive() {
        return active;
    }

    public static double localTrailDuration() {
        return localTrailDuration;
    }

    public static double localOthersTrailDuration() {
        return localOthersTrailDuration;
    }

    public static boolean localTrailsEnabled() {
        return localTrailsEnabled;
    }

    public static boolean localSonicBoomEnabled() {
        return localSonicBoomEnabled;
    }

    public static boolean localDopplerEnabled() {
        return localDopplerEnabled;
    }

    public static boolean localSpeedAudioEnabled() {
        return localSpeedAudioEnabled;
    }

    public static double serverTrailDuration() {
        return serverTrailDuration;
    }
}
