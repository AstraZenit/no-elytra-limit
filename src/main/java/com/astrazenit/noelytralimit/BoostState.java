package com.astrazenit.noelytralimit;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BoostState {
    private static final Map<UUID, Double> CURRENT_MAX = new HashMap<>();
    private static final double VANILLA_ROCKET_SPEED = 34.0;
    private static final double RESET_SPEED_THRESHOLD = 20.0;

    public static double getCurrentMax(UUID id) {
        return CURRENT_MAX.getOrDefault(id, VANILLA_ROCKET_SPEED);
    }

    public static void increaseMax(UUID id, double multiplier, double hardMax) {
        double current = getCurrentMax(id);
        double next = current * multiplier;

        if (hardMax > 0.0) {
            next = Math.min(next, hardMax);
        }

        CURRENT_MAX.put(id, next);
    }

    public static void tickPlayer(PlayerEntity player) {
        UUID id = player.getUuid();

        if (!player.isFallFlying()) {
            CURRENT_MAX.remove(id);
            return;
        }

        Vec3d vel = player.getVelocity();
        double speed = Math.sqrt(vel.x * vel.x + vel.y * vel.y + vel.z * vel.z) * 20.0;

        if (speed < RESET_SPEED_THRESHOLD) {
            CURRENT_MAX.remove(id);
        } else if (speed < getCurrentMax(id) * 0.6) {
            double current = getCurrentMax(id);
            CURRENT_MAX.put(id, Math.max(VANILLA_ROCKET_SPEED, current * 0.85));
        }
    }

    /**
     * Borra todos los máximos acumulados. Se llama al apagar/encender el mod
     * para que no queden valores residuales que el mixin del cohete siga leyendo.
     */
    public static void clearAll() {
        CURRENT_MAX.clear();
    }
}