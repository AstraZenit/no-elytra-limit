package com.astrazenit.noelytralimit;

import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Set;

/**
 * Rompe los bloques de vidrio que el jugador va a atravesar cuando vuela con elytra
 * a más de 20 m/s, permitiéndole seguir de largo sin chocar.
 */
public final class GlassBreakerManager {
    public static final double MIN_SPEED_MPS = 20.0;
    private static final int MAX_UPDATE_DEPTH = 512;

    private GlassBreakerManager() {
    }

    public static void tick(ServerPlayerEntity player) {
        Vec3d velocity = player.getVelocity();
        double speedMps = velocity.length() * 20.0;
        if (speedMps <= MIN_SPEED_MPS) {
            return;
        }

        if (!player.isFallFlying() && !isFastFallingWithElytra(player)) {
            return;
        }

        ServerWorld world = player.getServerWorld();
        Vec3d travel = velocity.multiply(1.25);
        double distance = travel.length();
        if (distance < 1.0E-4) {
            return;
        }

        int steps = Math.max(1, (int) Math.ceil(distance / 0.4));
        Box playerBox = player.getBoundingBox().expand(0.05);
        Set<BlockPos> broken = new HashSet<>();

        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            Box sample = playerBox.offset(travel.x * t, travel.y * t, travel.z * t);

            int minX = MathHelper.floor(sample.minX);
            int maxX = MathHelper.floor(sample.maxX - 1.0E-7);
            int minY = MathHelper.floor(sample.minY);
            int maxY = MathHelper.floor(sample.maxY - 1.0E-7);
            int minZ = MathHelper.floor(sample.minZ);
            int maxZ = MathHelper.floor(sample.maxZ - 1.0E-7);

            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (broken.contains(pos)) {
                            continue;
                        }
                        BlockState state = world.getBlockState(pos);
                        if (isGlass(state) && world.breakBlock(pos, false, player, MAX_UPDATE_DEPTH)) {
                            broken.add(pos);
                        }
                    }
                }
            }
        }
    }

    private static boolean isFastFallingWithElytra(ServerPlayerEntity player) {
        return player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)
                && !player.isOnGround()
                && !player.isTouchingWater()
                && !player.hasVehicle();
    }

    private static boolean isGlass(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        if (state.isIn(BlockTags.IMPERMEABLE)) {
            return true;
        }
        Identifier id = Registries.BLOCK.getId(state.getBlock());
        String path = id.getPath();
        return path.contains("glass") || path.contains("cristal");
    }
}
