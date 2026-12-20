package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.NoElytraLimit;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;

/**
 * Capa de viento/ruido en bucle para el jugador local cuando vuela a gran velocidad.
 */
public class SpeedWindSound extends MovingSoundInstance {
    private final ClientPlayerEntity player;
    private final float basePitch;
    private final float baseVolume;
    private final float pitchBoost;
    private final boolean highLayer;

    public SpeedWindSound(ClientPlayerEntity player, float basePitch, float baseVolume,
                          float pitchBoost, boolean highLayer) {
        super(NoElytraLimit.SPEED_WIND_SOUND, SoundCategory.PLAYERS, SoundInstance.createRandom());
        this.player = player;
        this.basePitch = basePitch;
        this.baseVolume = baseVolume;
        this.pitchBoost = pitchBoost;
        this.highLayer = highLayer;

        this.repeat = true;
        this.repeatDelay = 0;
        this.relative = true;
        this.attenuationType = SoundInstance.AttenuationType.NONE;
        this.volume = 0.001f;
        this.pitch = basePitch;
    }

    @Override
    public boolean shouldAlwaysPlay() {
        // Necesario para que SoundSystem no descarte la instancia cuando el volumen inicial es mínimo.
        return true;
    }

    public void stopNow() {
        setDone();
    }

    @Override
    public void tick() {
        if (player.isRemoved() || !SpeedAudioManager.shouldPlay(player)) {
            setDone();
            return;
        }

        float intensity = (float) SpeedAudioManager.getIntensity(player);
        if (intensity <= 0.001f) {
            setDone();
            return;
        }

        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();

        double volume = baseVolume * intensity * NoElytraLimit.SPEED_AUDIO_VOLUME;
        if (highLayer) {
            volume *= (0.35 + 0.65 * intensity);
        }
        this.volume = (float) Math.max(0.0, Math.min(1.5, volume));
        this.pitch = (float) Math.max(0.5, Math.min(2.0, basePitch + pitchBoost * intensity));
    }
}
