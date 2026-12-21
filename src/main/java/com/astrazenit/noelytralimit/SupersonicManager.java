package com.astrazenit.noelytralimit;

import com.astrazenit.noelytralimit.network.SupersonicEventPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lógica de servidor del sonic boom y de los eventos de audio supersónicos (flyby).
 */
public final class SupersonicManager {
    private static final double HYSTERESIS_MPS = 4.0;
    private static final long FLYBY_MIN_INTERVAL_TICKS = 10L;

    private static final Map<UUID, PlayerState> STATES = new HashMap<>();
    private static final Map<PairKey, FlybyState> FLYBY_STATES = new HashMap<>();

    private SupersonicManager() {
    }

    public static void tick(MinecraftServer server) {
        long now = server.getTicks();
        List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
        double threshold = Math.max(1.0, NoElytraLimit.SONIC_SPEED);

        for (ServerPlayerEntity source : players) {
            Vec3d velocity = source.getVelocity();
            double speedMps = velocity.length() * 20.0;
            boolean flying = isElytraFlying(source);
            boolean nowSupersonic = flying && speedMps > threshold;

            PlayerState state = STATES.computeIfAbsent(source.getUuid(), id -> new PlayerState());

            Vec3d currentOrigin = source.getPos().add(0.0, source.getHeight() * 0.5, 0.0);
            Vec3d previousOrigin = state.hasLastOrigin ? state.lastOrigin : currentOrigin;

            if (nowSupersonic && !state.supersonic) {
                long cooldownTicks = Math.max(0L, Math.round(NoElytraLimit.SONIC_BOOM_COOLDOWN * 20.0));
                if (NoElytraLimit.SONIC_BOOM_ENABLED && now - state.lastBoomTick >= cooldownTicks) {
                    triggerSonicBoom(source, velocity, players);
                    state.lastBoomTick = now;
                }
            }

            if (nowSupersonic) {
                state.supersonic = true;
            } else if (!flying || speedMps < threshold - HYSTERESIS_MPS) {
                state.supersonic = false;
            }

            if (NoElytraLimit.SPEED_AUDIO_ENABLED && nowSupersonic) {
                triggerFlybys(source, velocity, players, now, previousOrigin, currentOrigin);
            }

            state.lastOrigin = currentOrigin;
            state.hasLastOrigin = true;
        }

        if (now % 200L == 0L) {
            FLYBY_STATES.entrySet().removeIf(entry -> now - entry.getValue().lastSeenTick > 400L);
        }
    }

    private static void triggerSonicBoom(ServerPlayerEntity source, Vec3d velocity, List<ServerPlayerEntity> observers) {
        ServerWorld world = source.getServerWorld();
        Vec3d origin = source.getPos().add(0.0, source.getHeight() * 0.5, 0.0);

        // Efecto visible para todos los jugadores cercanos (incluidos clientes sin el mod).
        world.spawnParticles(ParticleTypes.SONIC_BOOM, origin.x, origin.y, origin.z, 1, 0.0, 0.0, 0.0, 0.0);
        world.spawnParticles(ParticleTypes.GUST, origin.x, origin.y, origin.z, 14, 1.2, 1.2, 1.2, 0.12);

        double radius = Math.max(8.0, NoElytraLimit.SONIC_BOOM_RADIUS);
        for (ServerPlayerEntity observer : observers) {
            Vec3d listenerPos = observer.getEyePos();
            double distance = listenerPos.distanceTo(origin);
            if (distance > radius) {
                continue;
            }
            Vec3d relativeVelocity = velocity.subtract(observer.getVelocity());
            sendEvent(observer, SupersonicEventPayload.TYPE_SONIC_BOOM, origin, velocity,
                    relativeVelocity, listenerPos, distance, radius);
        }
    }

    private static void triggerFlybys(ServerPlayerEntity source, Vec3d velocity,
                                      List<ServerPlayerEntity> observers, long now,
                                      Vec3d previousOrigin, Vec3d currentOrigin) {
        double radius = Math.max(2.0, Math.min(10.0, NoElytraLimit.FLYBY_RADIUS));

        for (ServerPlayerEntity observer : observers) {
            if (observer == source) {
                continue;
            }
            Vec3d listenerPos = observer.getEyePos();

            // Distancia mínima de la pasada al observador usando el segmento recorrido este tick.
            // Así no se pierden pasadas a 300 m/s que saltan varios bloques por tick.
            double passDistance = distanceToSegment(listenerPos, previousOrigin, currentOrigin);

            PairKey key = new PairKey(source.getUuid(), observer.getUuid());
            FlybyState state = FLYBY_STATES.computeIfAbsent(key, k -> new FlybyState());
            state.lastSeenTick = now;

            if (passDistance <= radius) {
                // Un disparo por cada pasada: se rearma al salir del radio.
                if (state.armed && now - state.lastTriggerTick >= FLYBY_MIN_INTERVAL_TICKS) {
                    state.armed = false;
                    state.lastTriggerTick = now;
                    Vec3d relativeVelocity = velocity.subtract(observer.getVelocity());
                    sendEvent(observer, SupersonicEventPayload.TYPE_FLYBY, currentOrigin, velocity,
                            relativeVelocity, listenerPos, Math.max(0.5, passDistance), radius);
                }
            } else {
                state.armed = true;
            }
        }
    }

    private static double distanceToSegment(Vec3d point, Vec3d start, Vec3d end) {
        Vec3d segment = end.subtract(start);
        double lengthSquared = segment.lengthSquared();
        if (lengthSquared < 1.0E-8) {
            return point.distanceTo(start);
        }
        double t = point.subtract(start).dotProduct(segment) / lengthSquared;
        t = Math.max(0.0, Math.min(1.0, t));
        Vec3d closest = start.add(segment.multiply(t));
        return point.distanceTo(closest);
    }

    private static void sendEvent(ServerPlayerEntity observer, byte type, Vec3d origin, Vec3d sourceVelocity,
                                  Vec3d relativeVelocity, Vec3d listenerPos, double distance, double radius) {
        if (!ServerPlayNetworking.canSend(observer, SupersonicEventPayload.ID)) {
            return;
        }

        double soundSpeed = Math.max(10.0, NoElytraLimit.SOUND_SPEED_MPS);
        double delay = Math.min(3.0, distance / soundSpeed);
        float pitch = computeDoppler(relativeVelocity, listenerPos.subtract(origin), soundSpeed);
        float volume;
        if (type == SupersonicEventPayload.TYPE_FLYBY) {
            // Flyby: solo cerca y bastante más fuerte cuanto más cerca pasa.
            double closeness = Math.max(0.0, 1.0 - distance / radius);
            volume = (float) (0.12 + 0.88 * Math.pow(closeness, 1.2));
        } else {
            volume = (float) Math.max(0.35, 1.0 - 0.55 * (distance / radius));
        }

        SupersonicEventPayload payload = new SupersonicEventPayload(
                type,
                origin.x, origin.y, origin.z,
                sourceVelocity.x, sourceVelocity.y, sourceVelocity.z,
                (float) delay,
                pitch,
                volume
        );
        ServerPlayNetworking.send(observer, payload);
    }

    private static float computeDoppler(Vec3d relativeVelocityPerTick, Vec3d fromSourceToListener, double soundSpeed) {
        if (!NoElytraLimit.DOPPLER_ENABLED) {
            return 1.0f;
        }
        double distance = fromSourceToListener.length();
        if (distance < 1.0E-4) {
            return 1.0f;
        }

        Vec3d direction = fromSourceToListener.multiply(1.0 / distance);
        double radialSpeed = relativeVelocityPerTick.multiply(20.0).dotProduct(direction);
        double maxRadial = soundSpeed * 0.9;
        radialSpeed = Math.max(-maxRadial, Math.min(maxRadial, radialSpeed));

        double factor = soundSpeed / (soundSpeed - radialSpeed);
        return (float) Math.max(0.55, Math.min(1.85, factor));
    }

    private static boolean isElytraFlying(ServerPlayerEntity player) {
        if (player.isFallFlying()) {
            return true;
        }
        return player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)
                && !player.isOnGround()
                && !player.isTouchingWater()
                && !player.hasVehicle()
                && !player.getAbilities().flying;
    }

    public static void clear() {
        STATES.clear();
        FLYBY_STATES.clear();
    }

    private static final class PlayerState {
        boolean supersonic = false;
        long lastBoomTick = -1_000_000L;
        Vec3d lastOrigin;
        boolean hasLastOrigin = false;
    }

    private static final class FlybyState {
        boolean armed = true;
        long lastTriggerTick = -1_000_000L;
        long lastSeenTick = 0L;
    }

    private record PairKey(UUID source, UUID observer) {
    }
}
