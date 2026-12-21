package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.NoElytraLimit;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Dibuja la onda de choque expansiva del sonic boom para los jugadores cercanos.
 */
public final class SonicBoomRenderer {
    // Pipeline emisivo translúcido de entidades (equivalente 1.21.1 a RenderTypes.eyes de 26.x).
    private static final RenderType RENDER_LAYER = RenderType.entityTranslucentEmissive(
            ResourceLocation.fromNamespaceAndPath(NoElytraLimit.MOD_ID, "textures/entity/elytra_trail.png"));
    private static final int SEGMENTS = 40;

    private SonicBoomRenderer() {
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        List<SupersonicClientManager.Shockwave> waves = SupersonicClientManager.getShockwaves();
        if (waves.isEmpty()) {
            return;
        }

        float tickDelta = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long now = SupersonicClientManager.getClientTick();
        Vec3 cameraPos = event.getCamera().getPosition();

        MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack matrices = event.getPoseStack();
        matrices.pushPose();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        PoseStack.Pose pose = matrices.last();
        VertexConsumer consumer = bufferSource.getBuffer(RENDER_LAYER);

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
            drawRing(consumer, pose, wave.pos, radius, thickness, 1, 0, 0, 0, 1, 0, alpha);
            drawRing(consumer, pose, wave.pos, radius, thickness, 1, 0, 0, 0, 0, 1, alpha);
            drawRing(consumer, pose, wave.pos, radius, thickness, 0, 1, 0, 0, 0, 1, alpha);
        }

        matrices.popPose();
        bufferSource.endBatch(RENDER_LAYER);
    }

    private static void drawRing(VertexConsumer consumer, PoseStack.Pose pose, Vec3 center,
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

            Vec3 radial0 = new Vec3(
                    ux * Math.cos(angle0) + vx * Math.sin(angle0),
                    uy * Math.cos(angle0) + vy * Math.sin(angle0),
                    uz * Math.cos(angle0) + vz * Math.sin(angle0)
            );
            Vec3 radial1 = new Vec3(
                    ux * Math.cos(angle1) + vx * Math.sin(angle1),
                    uy * Math.cos(angle1) + vy * Math.sin(angle1),
                    uz * Math.cos(angle1) + vz * Math.sin(angle1)
            );

            Vec3 p0Inner = center.add(radial0.scale(radius - thickness));
            Vec3 p0Outer = center.add(radial0.scale(radius + thickness));
            Vec3 p1Inner = center.add(radial1.scale(radius - thickness));
            Vec3 p1Outer = center.add(radial1.scale(radius + thickness));

            putVertex(consumer, pose, p0Inner, red, green, blue, alpha, 0.0f, 0.0f);
            putVertex(consumer, pose, p0Outer, red, green, blue, alpha, 1.0f, 0.0f);
            putVertex(consumer, pose, p1Outer, red, green, blue, alpha, 1.0f, 1.0f);
            putVertex(consumer, pose, p1Inner, red, green, blue, alpha, 0.0f, 1.0f);

            putVertex(consumer, pose, p0Inner, red, green, blue, alpha, 0.0f, 0.0f);
            putVertex(consumer, pose, p1Inner, red, green, blue, alpha, 0.0f, 1.0f);
            putVertex(consumer, pose, p1Outer, red, green, blue, alpha, 1.0f, 1.0f);
            putVertex(consumer, pose, p0Outer, red, green, blue, alpha, 1.0f, 0.0f);
        }
    }

    private static void putVertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 pos,
                                  int red, int green, int blue, int alpha, float u, float v) {
        consumer.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
                .setColor(red, green, blue, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0f, 1.0f, 0.0f);
    }
}
