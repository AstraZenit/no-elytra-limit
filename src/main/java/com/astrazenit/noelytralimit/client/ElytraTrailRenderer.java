package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.NoElytraLimit;
import com.astrazenit.noelytralimit.TrailColorMode;
import com.astrazenit.noelytralimit.TrailStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Renderiza las dos cintas (una por ala) de todos los jugadores visibles.
 * Cada jugador usa su color/estilo sincronizado; las estelas ajenas usan
 * la duración general configurada para "otros".
 */
public final class ElytraTrailRenderer {
    // Pipeline emisivo translúcido de entidades (equivalente 1.21.1 a RenderTypes.eyes de 26.x).
    private static final RenderType SOLID_LAYER = RenderType.entityTranslucentEmissive(
            ResourceLocation.fromNamespaceAndPath(NoElytraLimit.MOD_ID, "textures/entity/elytra_trail.png"));
    private static final RenderType GLOW_LAYER = RenderType.entityTranslucentEmissive(
            ResourceLocation.fromNamespaceAndPath(NoElytraLimit.MOD_ID, "textures/entity/elytra_trail_glow.png"));
    private static final double HALF_WIDTH_SOLID = 0.10;
    private static final double HALF_WIDTH_GLOW = 0.12;
    private static final double EPSILON = 1.0E-8;

    private static final double FIRST_PERSON_HIDE_SECONDS = 0.25;
    private static final double FIRST_PERSON_FADE_IN_SECONDS = 0.35;

    private ElytraTrailRenderer() {
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        if (!NoElytraLimit.TRAILS_ENABLED) {
            return;
        }
        if (ElytraTrailManager.getTrails().isEmpty()) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }

        Vec3 cameraPos = event.getCamera().getPosition();
        float tickDelta = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long currentTick = ElytraTrailManager.getCurrentTick();
        boolean firstPerson = client.options.getCameraType().isFirstPerson();

        MultiBufferSource.BufferSource bufferSource = client.renderBuffers().bufferSource();
        PoseStack matrices = event.getPoseStack();
        matrices.pushPose();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        PoseStack.Pose pose = matrices.last();

        for (ElytraTrailManager.PlayerTrail trail : ElytraTrailManager.getTrails()) {
            AbstractClientPlayer trailPlayer = trail.getPlayer();
            if (trailPlayer == null || trailPlayer.isRemoved()) {
                continue;
            }
            if (trail.getSegments(true).isEmpty() && trail.getSegments(false).isEmpty()) {
                continue;
            }

            UUID trailUuid = trail.getUuid();
            boolean local = trailUuid.equals(client.player.getUUID());
            double lifetime = local ? NoElytraLimit.TRAIL_DURATION : NoElytraLimit.OTHERS_TRAIL_DURATION;
            boolean infinite = lifetime < 0.0;

            TrailStyle style = TrailSettingsClient.getStyle(trailUuid);
            TrailColorMode colorMode = TrailSettingsClient.getColorMode(trailUuid);
            int[] gradientColors = TrailSettingsClient.getGradientColors(trailUuid);
            int color = TrailSettingsClient.getColor(trailUuid);

            Vec3 leftHead = null;
            Vec3 rightHead = null;
            if (trail.isEmitting()) {
                Vec3[] anchors = ElytraWingAnchorResolver.resolve(trailPlayer, tickDelta);
                leftHead = anchors[0];
                rightHead = anchors[1];
            }

            RenderType layer = style == TrailStyle.GLOW ? GLOW_LAYER : SOLID_LAYER;
            boolean hideNewest = firstPerson && local;
            double timeSeconds = (currentTick + tickDelta) / 20.0;

            VertexConsumer consumer = bufferSource.getBuffer(layer);
            renderWing(consumer, pose, trail.getSegments(true), leftHead,
                    currentTick, tickDelta, color, style, colorMode, gradientColors, timeSeconds,
                    lifetime, infinite, hideNewest, trail.isEmitting(), cameraPos);
            renderWing(consumer, pose, trail.getSegments(false), rightHead,
                    currentTick, tickDelta, color, style, colorMode, gradientColors, timeSeconds,
                    lifetime, infinite, hideNewest, trail.isEmitting(), cameraPos);
        }

        matrices.popPose();
        // Vaciar solo nuestras capas para no alterar otros listeners del mismo stage.
        bufferSource.endBatch(SOLID_LAYER);
        bufferSource.endBatch(GLOW_LAYER);
    }

    private static void renderWing(VertexConsumer consumer, PoseStack.Pose pose,
                                   List<ElytraTrailManager.TrailSegment> segments, Vec3 head,
                                   long currentTick, float tickDelta,
                                   int color, TrailStyle style,
                                   TrailColorMode colorMode, int[] gradientColors, double timeSeconds,
                                   double lifetime, boolean infinite, boolean hideNewest,
                                   boolean emitting, Vec3 cameraPos) {
        for (int segmentIndex = 0; segmentIndex < segments.size(); segmentIndex++) {
            ElytraTrailManager.TrailSegment segment = segments.get(segmentIndex);
            boolean isActiveLast = emitting && segmentIndex == segments.size() - 1;

            List<RenderPoint> renderPoints = new ArrayList<>(segment.points.size() + 1);
            for (ElytraTrailManager.TrailPoint point : segment.points) {
                if (isActiveLast && point.tick >= currentTick) {
                    // El punto más nuevo se sustituye por la cabeza interpolada al renderizar.
                    continue;
                }

                double age = Math.max(0.0, (currentTick - point.tick + tickDelta) / 20.0);
                if (infinite || age < lifetime) {
                    renderPoints.add(new RenderPoint(point.pos, age));
                }
            }

            if (isActiveLast && head != null) {
                renderPoints.add(new RenderPoint(head, tickDelta / 20.0));
            }

            drawRibbon(consumer, pose, cameraPos, renderPoints, color, colorMode, gradientColors,
                    timeSeconds, lifetime, infinite, style, hideNewest);
        }
    }

    private static void drawRibbon(VertexConsumer consumer, PoseStack.Pose pose, Vec3 cameraPos,
                                   List<RenderPoint> points, int color,
                                   TrailColorMode colorMode, int[] gradientColors, double timeSeconds,
                                   double lifetime, boolean infinite, TrailStyle style, boolean hideNewest) {
        int count = points.size();
        if (count < 2) {
            return;
        }

        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;

        boolean glow = style == TrailStyle.GLOW;
        double baseHalfWidth = glow ? HALF_WIDTH_GLOW : HALF_WIDTH_SOLID;

        Vec3[] sides = new Vec3[count];
        double[] widths = new double[count];
        int[] alphas = new int[count];
        int[] reds = new int[count];
        int[] greens = new int[count];
        int[] blues = new int[count];
        boolean[] valid = new boolean[count];

        for (int i = 0; i < count; i++) {
            RenderPoint point = points.get(i);
            double remaining = infinite ? 1.0 : clamp01(1.0 - point.ageSeconds / lifetime);
            widths[i] = baseHalfWidth * (glow ? (0.35 + 0.65 * remaining) : 1.0);

            // Fade out progresivo desde el origen (opaco) hasta la cola (transparente).
            double alphaFactor = remaining;
            if (hideNewest) {
                double visible = clamp01((point.ageSeconds - FIRST_PERSON_HIDE_SECONDS)
                        / FIRST_PERSON_FADE_IN_SECONDS);
                alphaFactor *= smoothstep(visible);
            }
            alphas[i] = (int) Math.round(255.0 * alphaFactor);

            if (colorMode == TrailColorMode.RAINBOW) {
                // Arcoíris animado en el tiempo + degradado a lo largo de la estela.
                double hue = ((timeSeconds * 100.0 + point.ageSeconds * 160.0) % 360.0 + 360.0) % 360.0;
                int rgb = hsbToRgb((float) hue);
                reds[i] = (rgb >> 16) & 0xFF;
                greens[i] = (rgb >> 8) & 0xFF;
                blues[i] = rgb & 0xFF;
            } else if (colorMode == TrailColorMode.GRADIENT) {
                // Degradado personalizado: recorre las paradas de ida y vuelta (ping-pong)
                // interpolando directamente en RGB entre colores consecutivos.
                double phase = (timeSeconds * 0.35 + point.ageSeconds * 0.7) % 2.0;
                if (phase < 0.0) {
                    phase += 2.0;
                }
                double position = phase <= 1.0 ? phase : 2.0 - phase;
                int rgb = sampleGradient(gradientColors, position);
                reds[i] = (rgb >> 16) & 0xFF;
                greens[i] = (rgb >> 8) & 0xFF;
                blues[i] = rgb & 0xFF;
            } else {
                reds[i] = red;
                greens[i] = green;
                blues[i] = blue;
            }

            Vec3 tangent = computeTangent(points, i);
            if (tangent.lengthSqr() < EPSILON) {
                valid[i] = false;
                continue;
            }

            Vec3 side = tangent.cross(cameraPos.subtract(point.pos));
            if (side.lengthSqr() < EPSILON) {
                valid[i] = false;
                continue;
            }

            sides[i] = side.normalize();
            valid[i] = true;
        }

        for (int i = 0; i < count - 1; i++) {
            if (!valid[i] || !valid[i + 1]) {
                continue;
            }
            if (alphas[i] <= 0 && alphas[i + 1] <= 0) {
                continue;
            }

            RenderPoint p0 = points.get(i);
            RenderPoint p1 = points.get(i + 1);
            if (p1.pos.subtract(p0.pos).lengthSqr() < EPSILON) {
                continue;
            }

            Vec3 side0 = sides[i].scale(widths[i]);
            Vec3 side1 = sides[i + 1].scale(widths[i + 1]);

            Vec3 a = p0.pos.subtract(side0);
            Vec3 b = p1.pos.subtract(side1);
            Vec3 c = p1.pos.add(side1);
            Vec3 d = p0.pos.add(side0);

            // Ambas caras: el pipeline emisivo (eyes) tiene cull activo, así que
            // siempre se conserva la cara que mira a la cámara.
            putVertex(consumer, pose, a, reds[i], greens[i], blues[i], alphas[i], 0.0f, 0.0f);
            putVertex(consumer, pose, b, reds[i + 1], greens[i + 1], blues[i + 1], alphas[i + 1], 0.0f, 1.0f);
            putVertex(consumer, pose, c, reds[i + 1], greens[i + 1], blues[i + 1], alphas[i + 1], 1.0f, 1.0f);
            putVertex(consumer, pose, d, reds[i], greens[i], blues[i], alphas[i], 1.0f, 0.0f);

            putVertex(consumer, pose, d, reds[i], greens[i], blues[i], alphas[i], 1.0f, 0.0f);
            putVertex(consumer, pose, c, reds[i + 1], greens[i + 1], blues[i + 1], alphas[i + 1], 1.0f, 1.0f);
            putVertex(consumer, pose, b, reds[i + 1], greens[i + 1], blues[i + 1], alphas[i + 1], 0.0f, 1.0f);
            putVertex(consumer, pose, a, reds[i], greens[i], blues[i], alphas[i], 0.0f, 0.0f);
        }
    }

    private static int sampleGradient(int[] colors, double t) {
        if (colors == null || colors.length == 0) {
            return 0xFFFFFF;
        }
        if (colors.length == 1) {
            return colors[0] & 0xFFFFFF;
        }
        double clamped = clamp01(t);
        double scaled = clamped * (colors.length - 1);
        int index = (int) Math.floor(scaled);
        if (index >= colors.length - 1) {
            return colors[colors.length - 1] & 0xFFFFFF;
        }
        double f = scaled - index;
        int c0 = colors[index] & 0xFFFFFF;
        int c1 = colors[index + 1] & 0xFFFFFF;
        int r = (int) Math.round(((c0 >> 16) & 0xFF) * (1.0 - f) + ((c1 >> 16) & 0xFF) * f);
        int g = (int) Math.round(((c0 >> 8) & 0xFF) * (1.0 - f) + ((c1 >> 8) & 0xFF) * f);
        int b = (int) Math.round((c0 & 0xFF) * (1.0 - f) + (c1 & 0xFF) * f);
        return (r << 16) | (g << 8) | b;
    }

    private static int hsbToRgb(float hue) {
        float h = ((hue % 360.0f) + 360.0f) % 360.0f / 60.0f;
        float x = 1.0f - Math.abs((h % 2.0f) - 1.0f);
        float r;
        float g;
        float b;
        if (h < 1.0f) {
            r = 1.0f; g = x; b = 0.0f;
        } else if (h < 2.0f) {
            r = x; g = 1.0f; b = 0.0f;
        } else if (h < 3.0f) {
            r = 0.0f; g = 1.0f; b = x;
        } else if (h < 4.0f) {
            r = 0.0f; g = x; b = 1.0f;
        } else if (h < 5.0f) {
            r = x; g = 0.0f; b = 1.0f;
        } else {
            r = 1.0f; g = 0.0f; b = x;
        }
        return (Math.round(r * 255.0f) << 16) | (Math.round(g * 255.0f) << 8) | Math.round(b * 255.0f);
    }

    private static Vec3 computeTangent(List<RenderPoint> points, int index) {
        RenderPoint current = points.get(index);
        if (index > 0 && index < points.size() - 1) {
            Vec3 tangent = points.get(index + 1).pos.subtract(points.get(index - 1).pos);
            if (tangent.lengthSqr() >= EPSILON) {
                return tangent;
            }
        }
        if (index < points.size() - 1) {
            Vec3 tangent = points.get(index + 1).pos.subtract(current.pos);
            if (tangent.lengthSqr() >= EPSILON) {
                return tangent;
            }
        }
        if (index > 0) {
            Vec3 tangent = current.pos.subtract(points.get(index - 1).pos);
            if (tangent.lengthSqr() >= EPSILON) {
                return tangent;
            }
        }
        return Vec3.ZERO;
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

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static double smoothstep(double value) {
        return value * value * (3.0 - 2.0 * value);
    }

    private static final class RenderPoint {
        final Vec3 pos;
        final double ageSeconds;

        RenderPoint(Vec3 pos, double ageSeconds) {
            this.pos = pos;
            this.ageSeconds = ageSeconds;
        }
    }
}
