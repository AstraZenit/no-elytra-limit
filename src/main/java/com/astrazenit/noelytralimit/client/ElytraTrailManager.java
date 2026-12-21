package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.NoElytraLimit;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Guarda los puntos de las dos estelas (ala izquierda y ala derecha) de TODOS los
 * jugadores visibles en el cliente. Para el jugador local usa su velocidad real;
 * para los demás estima la velocidad a partir del desplazamiento por tick.
 */
public final class ElytraTrailManager {
    public static final double MIN_SPEED_MPS = 10.0;

    private static final Map<UUID, PlayerTrail> TRAILS = new HashMap<>();

    private static ClientWorld lastWorld;
    private static long currentTick = 0;

    private ElytraTrailManager() {
    }

    public static void tick(MinecraftClient client) {
        currentTick++;

        if (!NoElytraLimit.TRAILS_ENABLED) {
            clearData();
            return;
        }

        if (client.player == null || client.world == null) {
            clearData();
            return;
        }

        if (lastWorld != client.world) {
            lastWorld = client.world;
            clearData();
        }

        Set<UUID> seen = new HashSet<>();

        // Jugador local primero.
        processPlayer(client, client.player, true, seen);

        // Resto de jugadores visibles en el mundo cliente.
        for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
            if (seen.contains(player.getUuid())) {
                continue;
            }
            processPlayer(client, player, false, seen);
        }

        TRAILS.entrySet().removeIf(entry -> !seen.contains(entry.getKey()));
    }

    private static void processPlayer(MinecraftClient client, AbstractClientPlayerEntity player,
                                      boolean local, Set<UUID> seen) {
        UUID id = player.getUuid();
        seen.add(id);

        PlayerTrail trail = TRAILS.computeIfAbsent(id, uuid -> new PlayerTrail(uuid));
        trail.player = player;

        double speedMps;
        if (local) {
            speedMps = player.getVelocity().length() * 20.0;
        } else if (trail.hasLastPos) {
            double measured = player.getPos().distanceTo(trail.lastPos) * 20.0;
            speedMps = Double.isFinite(measured) && measured < 2000.0 ? measured : 0.0;
        } else {
            speedMps = 0.0;
        }
        if (!local) {
            trail.lastPos = player.getPos();
            trail.hasLastPos = true;
            trail.player = player;
        }

        double lifetime = local ? NoElytraLimit.TRAIL_DURATION : NoElytraLimit.OTHERS_TRAIL_DURATION;
        trail.prune(currentTick, lifetime);

        if (shouldEmit(player, speedMps)) {
            Vec3d[] anchors = ElytraWingAnchorResolver.resolve(player, 1.0f);

            boolean startNewSegment = !trail.emitting
                    || currentTick - trail.lastEmitTick > 1
                    || trail.latestSegment(true) == null
                    || trail.latestSegment(false) == null;

            trail.addPoint(true, anchors[0], currentTick, startNewSegment);
            trail.addPoint(false, anchors[1], currentTick, startNewSegment);
            trail.lastEmitTick = currentTick;
            trail.emitting = true;
        } else {
            trail.emitting = false;
        }
    }

    private static boolean shouldEmit(AbstractClientPlayerEntity player, double speedMps) {
        if (speedMps < MIN_SPEED_MPS) {
            return false;
        }
        if (!player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)) {
            return false;
        }
        if (player.isFallFlying()) {
            return true;
        }
        return !player.isOnGround()
                && !player.isTouchingWater()
                && !player.hasVehicle()
                && !player.getAbilities().flying;
    }

    public static Collection<PlayerTrail> getTrails() {
        return TRAILS.values();
    }

    public static long getCurrentTick() {
        return currentTick;
    }

    public static void clear() {
        lastWorld = null;
        clearData();
    }

    private static void clearData() {
        TRAILS.clear();
    }

    public static final class PlayerTrail {
        private final UUID uuid;
        private AbstractClientPlayerEntity player;
        private final List<TrailSegment> leftSegments = new ArrayList<>();
        private final List<TrailSegment> rightSegments = new ArrayList<>();
        private boolean emitting = false;
        private long lastEmitTick = Long.MIN_VALUE;
        private Vec3d lastPos = Vec3d.ZERO;
        private boolean hasLastPos = false;

        private PlayerTrail(UUID uuid) {
            this.uuid = uuid;
        }

        private void addPoint(boolean left, Vec3d pos, long tick, boolean startNewSegment) {
            List<TrailSegment> segments = left ? leftSegments : rightSegments;
            TrailSegment segment;
            if (startNewSegment || segments.isEmpty()) {
                segment = new TrailSegment();
                segments.add(segment);
            } else {
                segment = segments.get(segments.size() - 1);
            }
            segment.points.add(new TrailPoint(pos, tick));
        }

        private TrailSegment latestSegment(boolean left) {
            List<TrailSegment> segments = left ? leftSegments : rightSegments;
            return segments.isEmpty() ? null : segments.get(segments.size() - 1);
        }

        private void prune(long now, double lifetimeSeconds) {
            if (lifetimeSeconds < 0.0) {
                return;
            }
            pruneSegments(leftSegments, now, lifetimeSeconds);
            pruneSegments(rightSegments, now, lifetimeSeconds);
        }

        private static void pruneSegments(List<TrailSegment> segments, long now, double lifetimeSeconds) {
            for (TrailSegment segment : segments) {
                segment.points.removeIf(point -> (now - point.tick) / 20.0 > lifetimeSeconds);
            }
            segments.removeIf(segment -> segment.points.isEmpty());
        }

        public UUID getUuid() {
            return uuid;
        }

        public AbstractClientPlayerEntity getPlayer() {
            return player;
        }

        public List<TrailSegment> getSegments(boolean leftWing) {
            return leftWing ? leftSegments : rightSegments;
        }

        public boolean isEmitting() {
            return emitting;
        }
    }

    public static final class TrailSegment {
        public final List<TrailPoint> points = new ArrayList<>();
    }

    public static final class TrailPoint {
        public final Vec3d pos;
        public final long tick;

        public TrailPoint(Vec3d pos, long tick) {
            this.pos = pos;
            this.tick = tick;
        }
    }
}
