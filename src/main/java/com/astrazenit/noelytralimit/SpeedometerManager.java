package com.astrazenit.noelytralimit;

import net.minecraft.network.packet.s2c.play.OverlayMessageS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SpeedometerManager {
    public static boolean ENABLED = false;
    private static final Map<UUID, Vec3d> lastPositions = new HashMap<>();

    public static void tick(ServerPlayerEntity player) {
        if (!ENABLED) {
            lastPositions.remove(player.getUuid());
            return;
        }

        if (!player.isFallFlying()) {
            lastPositions.remove(player.getUuid());
            return;
        }

        UUID id = player.getUuid();
        Vec3d currentPos = player.getPos();
        Vec3d lastPos = lastPositions.getOrDefault(id, currentPos);

        double realBps = currentPos.distanceTo(lastPos) * 20.0;
        double velBps = player.getVelocity().length() * 20.0;

        lastPositions.put(id, currentPos);

        // Si el mod está apagado → límite vanilla. Si MAX_SPEED <= 0 → infinito.
        String maxStr;
        if (!NoElytraLimit.ENABLED) {
            maxStr = "Vanilla";
        } else if (NoElytraLimit.MAX_SPEED <= 0.0) {
            maxStr = "Infinite";
        } else {
            maxStr = String.format("%.0f", NoElytraLimit.MAX_SPEED);
        }

        String msg = String.format("§bVel: §f%.1f bps §e| §aReal (Pos): §f%.1f bps §7(Max: %s)",
                velBps, realBps, maxStr);

        player.networkHandler.sendPacket(new OverlayMessageS2CPacket(Text.literal(msg)));
    }

    public static void clear() {
        lastPositions.clear();
    }
}