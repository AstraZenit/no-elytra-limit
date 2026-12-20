package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.NoElytraLimit;
import com.astrazenit.noelytralimit.network.SupersonicEventPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Gestiona en el cliente los eventos recibidos del servidor:
 * - programa los sonidos con retardo (velocidad del sonido) y pitch Doppler,
 * - crea las ondas de choque visuales del sonic boom,
 * - actualiza el audio de velocidad del jugador local.
 */
public final class SupersonicClientManager {
    public static final int SHOCKWAVE_DURATION_TICKS = 12; // 0.6 s

    private static final List<DelayedSound> PENDING_SOUNDS = new ArrayList<>();
    private static final List<Shockwave> SHOCKWAVES = new ArrayList<>();

    private static long clientTick = 0;

    private SupersonicClientManager() {
    }

    public static void tick(MinecraftClient client) {
        clientTick++;

        if (client.world == null || client.player == null) {
            PENDING_SOUNDS.clear();
            SHOCKWAVES.clear();
            SpeedAudioManager.stop(client);
            return;
        }

        Iterator<DelayedSound> iterator = PENDING_SOUNDS.iterator();
        while (iterator.hasNext()) {
            DelayedSound sound = iterator.next();
            sound.remainingTicks--;
            if (sound.remainingTicks <= 0) {
                playSound(client, sound);
                iterator.remove();
            }
        }

        SHOCKWAVES.removeIf(wave -> clientTick - wave.startTick > SHOCKWAVE_DURATION_TICKS);
        SpeedAudioManager.tick(client);
    }

    public static void handlePayload(SupersonicEventPayload payload) {
        Vec3d pos = new Vec3d(payload.x(), payload.y(), payload.z());
        if (payload.type() == SupersonicEventPayload.TYPE_SONIC_BOOM) {
            SHOCKWAVES.add(new Shockwave(pos, clientTick));
        }

        float volume = payload.volume();
        if (payload.type() == SupersonicEventPayload.TYPE_FLYBY) {
            volume *= (float) NoElytraLimit.SPEED_AUDIO_VOLUME;
        }

        int delayTicks = Math.max(0, (int) Math.ceil(payload.delaySeconds() * 20.0));
        DelayedSound sound = new DelayedSound(payload.type(), pos, payload.pitch(), volume, delayTicks);
        if (delayTicks <= 0) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null) {
                playSound(client, sound);
            }
        } else {
            PENDING_SOUNDS.add(sound);
        }
    }

    private static void playSound(MinecraftClient client, DelayedSound delayedSound) {
        SoundEvent soundEvent = delayedSound.type == SupersonicEventPayload.TYPE_SONIC_BOOM
                ? NoElytraLimit.SONIC_BOOM_SOUND
                : NoElytraLimit.FLYBY_SOUND;
        if (soundEvent == null || delayedSound.volume <= 0.001f) {
            return;
        }

        PositionedSoundInstance instance = new PositionedSoundInstance(
                soundEvent,
                SoundCategory.PLAYERS,
                delayedSound.volume,
                delayedSound.pitch,
                SoundInstance.createRandom(),
                delayedSound.pos.x,
                delayedSound.pos.y,
                delayedSound.pos.z
        );
        client.getSoundManager().play(instance);
    }

    public static void clear(MinecraftClient client) {
        PENDING_SOUNDS.clear();
        SHOCKWAVES.clear();
        if (client != null) {
            SpeedAudioManager.stop(client);
        }
    }

    public static long getClientTick() {
        return clientTick;
    }

    public static List<Shockwave> getShockwaves() {
        return SHOCKWAVES;
    }

    public static final class Shockwave {
        public final Vec3d pos;
        public final long startTick;

        public Shockwave(Vec3d pos, long startTick) {
            this.pos = pos;
            this.startTick = startTick;
        }
    }

    private static final class DelayedSound {
        final byte type;
        final Vec3d pos;
        final float pitch;
        final float volume;
        int remainingTicks;

        DelayedSound(byte type, Vec3d pos, float pitch, float volume, int remainingTicks) {
            this.type = type;
            this.pos = pos;
            this.pitch = pitch;
            this.volume = volume;
            this.remainingTicks = remainingTicks;
        }
    }
}
