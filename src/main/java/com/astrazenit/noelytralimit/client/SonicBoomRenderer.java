package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.NoElytraLimit;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Dibuja la onda de choque expansiva del sonic boom para los jugadores cercanos.
 */
public final class SonicBoomRenderer {
    private static final RenderLayer RENDER_LAYER = RenderLayer.getEntityTranslucentEmissive(
            Identifier.of(NoElytraLimit.MOD_ID, "textures/entity/elytra_trail.png"));
    private static final int SEGMENTS = 40;

    private SonicBoomRenderer() {
    }

    public static void render(WorldRenderContext context) {
        if (context.consumers() == null || context.matrixStack() == null) {
            return;
        }
        List<SupersonicClientManager.Shockwave> waves = SupersonicClientManager.getShockwaves();
        if (waves.isEmpty()) {
            return;
        }

        float tickDelta = context.tickCounter().getTickDelta(false);
        long now = SupersonicClientManager.getClientTick();
        Vec3d cameraPos = context.camera().getPos();

        MatrixStack matrices = context.matrixStack();
        matrices.push();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        VertexConsumer consumer = context.consumers().getBuffer(RENDER_LAYER);

        for (SupersonicClientManager.Shockwave wave : waves) {
            double progress = (now + tickDelta - wave.startTick) / (double) SupersonicClientManager.SHOCKWAVE_DURATION_TICKS;
            if (progress < 0.0 || progress > 1.0) {
                continue;
            }

            double radius = 0.5 + progress * 8.0;
            double thickness = 0.16 + progress * 0.45;
            int alpha = (int) Math.round(230.0 * (1.0 - progress) * (1.0 - progress));
            if (alpha <= 0) {
                continue;
            }

            // Tres anillos ortogonales para que la onda se vea desde cualquier ángulo.
            drawRing(consumer, matrix, wave.pos, radius, thickness, 1, 0, 0, 0, 1, 0, alpha);
            drawRing(consumer, matrix, wave.pos, radius, thickness, 1, 0, 0, 0, 0, 1, alpha);
            drawRing(consumer, matrix, wave.pos, radius, thickness, 0, 1, 0, 0, 0, 1, alpha);
        }

        matrices.pop();
    }

    private static void drawRing(VertexConsumer consumer, Matrix4f matrix, Vec3d center,
                                 double radius, double thickness,
                                 double ux, double uy, double uz,
                                 double vx, double vy, double vz,
                                 int alpha) {
        int red = 205;
        int green = 240;
        int blue = 255;

        for (int i = 0; i < SEGMENTS; i++) {
            double angle0 = (Math.PI * 2.0 * i) / SEGMENTS;
            double angle1 = (Math.PI * 2.0 * (i + 1)) / SEGMENTS;

            Vec3d radial0 = new Vec3d(
                    ux * Math.cos(angle0) + vx * Math.sin(angle0),
                    uy * Math.cos(angle0) + vy * Math.sin(angle0),
                    uz * Math.cos(angle0) + vz * Math.sin(angle0)
            );
            Vec3d radial1 = new Vec3d(
                    ux * Math.cos(angle1) + vx * Math.sin(angle1),
                    uy * Math.cos(angle1) + vy * Math.sin(angle1),
                    uz * Math.cos(angle1) + vz * Math.sin(angle1)
            );

            Vec3d p0Inner = center.add(radial0.multiply(radius - thickness));
            Vec3d p0Outer = center.add(radial0.multiply(radius + thickness));
            Vec3d p1Inner = center.add(radial1.multiply(radius - thickness));
            Vec3d p1Outer = center.add(radial1.multiply(radius + thickness));

            putVertex(consumer, matrix, p0Inner, red, green, blue, alpha, 0.0f, 0.0f);
            putVertex(consumer, matrix, p0Outer, red, green, blue, alpha, 1.0f, 0.0f);
            putVertex(consumer, matrix, p1Outer, red, green, blue, alpha, 1.0f, 1.0f);
            putVertex(consumer, matrix, p1Inner, red, green, blue, alpha, 0.0f, 1.0f);
        }
    }

    private static void putVertex(VertexConsumer consumer, Matrix4f matrix, Vec3d pos,
                                  int red, int green, int blue, int alpha, float u, float v) {
        consumer.vertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z)
                .color(red, green, blue, alpha)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(0.0f, 1.0f, 0.0f);
    }
}
