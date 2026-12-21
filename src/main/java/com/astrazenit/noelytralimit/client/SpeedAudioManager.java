package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.NoElytraLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

/**
 * Mezcla dinámica de capas de sonido para el jugador que vuela muy rápido:
 * viento/rumble grave + capa aguda distorsionada, controladas por velocidad.
 */
public final class SpeedAudioManager {
    private static SpeedWindSound lowLayer;
    private static SpeedWindSound highLayer;

    private SpeedAudioManager() {
    }

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.level == null
                || !NoElytraLimit.SPEED_AUDIO_ENABLED
                || !shouldPlay(player)
                || getIntensity(player) <= 0.001) {
            stop(client);
            return;
        }

        if (lowLayer == null || lowLayer.isStopped()) {
            lowLayer = new SpeedWindSound(player, 0.55f, 0.90f, 0.15f, false);
            client.getSoundManager().play(lowLayer);
        }
        if (highLayer == null || highLayer.isStopped()) {
            highLayer = new SpeedWindSound(player, 1.35f, 0.55f, 0.45f, true);
            client.getSoundManager().play(highLayer);
        }
    }

    public static boolean shouldPlay(LocalPlayer player) {
        if (!NoElytraLimit.SPEED_AUDIO_ENABLED) {
            return false;
        }
        if (player.isFallFlying()) {
            return true;
        }
        return player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
                && !player.onGround()
                && !player.isInWater()
                && !player.isPassenger()
                && !player.getAbilities().flying;
    }

    public static double getIntensity(LocalPlayer player) {
        double speedMps = player.getDeltaMovement().length() * 20.0;
        double threshold = Math.max(1.0, NoElytraLimit.SONIC_SPEED);
        double start = threshold * 0.65;
        double full = threshold + 12.0;
        if (speedMps <= start) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, (speedMps - start) / (full - start)));
    }

    public static void stop(Minecraft client) {
        if (lowLayer != null) {
            client.getSoundManager().stop(lowLayer);
            lowLayer.stopNow();
            lowLayer = null;
        }
        if (highLayer != null) {
            client.getSoundManager().stop(highLayer);
            highLayer.stopNow();
            highLayer = null;
        }
    }
}
