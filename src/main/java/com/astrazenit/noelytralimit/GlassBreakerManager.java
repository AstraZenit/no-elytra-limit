package com.astrazenit.noelytralimit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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

    public static void tick(ServerPlayer player) {
        Vec3 velocity = player.getDeltaMovement();
        double speedMps = velocity.length() * 20.0;
        if (speedMps <= MIN_SPEED_MPS) {
            return;
        }

        if (!player.isFallFlying() && !isFastFallingWithElytra(player)) {
            return;
        }

        ServerLevel world = player.serverLevel();
        Vec3 travel = velocity.scale(1.25);
        double distance = travel.length();
        if (distance < 1.0E-4) {
            return;
        }

        int steps = Math.max(1, (int) Math.ceil(distance / 0.4));
        AABB playerBox = player.getBoundingBox().inflate(0.05);
        Set<BlockPos> broken = new HashSet<>();

        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            AABB sample = playerBox.move(travel.x * t, travel.y * t, travel.z * t);

            int minX = Mth.floor(sample.minX);
            int maxX = Mth.floor(sample.maxX - 1.0E-7);
            int minY = Mth.floor(sample.minY);
            int maxY = Mth.floor(sample.maxY - 1.0E-7);
            int minZ = Mth.floor(sample.minZ);
            int maxZ = Mth.floor(sample.maxZ - 1.0E-7);

            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (broken.contains(pos)) {
                            continue;
                        }
                        BlockState state = world.getBlockState(pos);
                        if (isGlass(state) && world.destroyBlock(pos, false, player, MAX_UPDATE_DEPTH)) {
                            broken.add(pos);
                        }
                    }
                }
            }
        }
    }

    private static boolean isFastFallingWithElytra(ServerPlayer player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
                && !player.onGround()
                && !player.isInWater()
                && !player.isPassenger();
    }

    private static boolean isGlass(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        if (state.is(BlockTags.IMPERMEABLE)) {
            return true;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String path = id.getPath();
        return path.contains("glass") || path.contains("cristal");
    }
}
