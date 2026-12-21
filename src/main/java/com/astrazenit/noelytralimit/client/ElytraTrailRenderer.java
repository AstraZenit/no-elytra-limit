package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.NoElytraLimit;
import com.astrazenit.noelytralimit.TrailColorMode;
import com.astrazenit.noelytralimit.TrailStyle;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Renderiza las dos cintas (una por ala) de todos los jugadores visibles.
 * Cada jugador usa su color/estilo sincronizado; las estelas ajenas usan
 * la duración general configurada para "otros".
 */
public final class ElytraTrailRenderer {
    private static final RenderLayer SOLID_LAYER = RenderLayer.getEntityTranslucentEmissive(
            Identifier.of(NoElytraLimit.MOD_ID, "textures/entity/elytra_trail.png"));
    private static final RenderLayer GLOW_LAYER = RenderLayer.getEntityTranslucentEmissive(
            Identifier.of(NoElytraLimit.MOD_ID, "textures/entity/elytra_trail_glow.png"));

    private static final double HALF_WIDTH_SOLID = 0.10;
    private static final double HALF_WIDTH_GLOW = 0.12;
    private static final double EPSILON = 1.0E-8;

    private static final double FIRST_PERSON_HIDE_SECONDS = 0.25;
    private static final double FIRST_PERSON_FADE_IN_SECONDS = 0.35;

    private ElytraTrailRenderer() {
    }

    public static void render(WorldRenderContext context) {
        if (context.consumers() == null || context.matrixStack() == null) {
            return;
        }
        if (!NoElytraLimit.TRAILS_ENABLED) {
            return;
        }
        if (ElytraTrailManager.getTrails().isEmpty()) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }

        float tickDelta = context.tickCounter().getTickDelta(false);
        long currentTick = ElytraTrailManager.getCurrentTick();
        boolean firstPerson = !context.camera().isThirdPerson();

        Vec3d cameraPos = context.camera().getPos();
        MatrixStack matrices = context.matrixStack();
        matrices.push();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        Matrix4f matrix = matrices.peek().getPositionMatrix();

        for (ElytraTrailManager.PlayerTrail trail : ElytraTrailManager.getTrails()) {
            AbstractClientPlayerEntity trailPlayer = trail.getPlayer();
            if (trailPlayer == null || trailPlayer.isRemoved()) {
                continue;
            }
            if (trail.getSegments(true).isEmpty() && trail.getSegments(false).isEmpty()) {
                continue;
            }

            UUID trailUuid = trail.getUuid();
            boolean local = trailUuid.equals(client.player.getUuid());
            double lifetime = local ? NoElytraLimit.TRAIL_DURATION : NoElytraLimit.OTHERS_TRAIL_DURATION;
            boolean infinite = lifetime < 0.0;

            TrailStyle style = TrailSettingsClient.getStyle(trailUuid);
            TrailColorMode colorMode = TrailSettingsClient.getColorMode(trailUuid);
            int[] gradientColors = TrailSettingsClient.getGradientColors(trailUuid);
            int color = TrailSettingsClient.getColor(trailUuid);
            int red = (color >> 16) & 0xFF;
            int green = (color >> 8) & 0xFF;
            int blue = color & 0xFF;

            Vec3d leftHead = null;
            Vec3d rightHead = null;
            if (trail.isEmitting()) {
                Vec3d[] anchors = ElytraWingAnchorResolver.resolve(trailPlayer, tickDelta);
                leftHead = anchors[0];
                rightHead = anchors[1];
            }

            VertexConsumer consumer = context.consumers().getBuffer(
                    style == TrailStyle.GLOW ? GLOW_LAYER : SOLID_LAYER);

            // Solo ocultamos la parte recién creada en primera persona para la estela propia.
            boolean hideNewest = firstPerson && local;
            double timeSeconds = (currentTick + tickDelta) / 20.0;

            renderWing(consumer, matrix, cameraPos, trail.getSegments(true), leftHead,
                    currentTick, tickDelta, red, green, blue, style, colorMode, gradientColors, timeSeconds,
                    lifetime, infinite, hideNewest, trail.isEmitting());
            renderWing(consumer, matrix, cameraPos, trail.getSegments(false), rightHead,
                    currentTick, tickDelta, red, green, blue, style, colorMode, gradientColors, timeSeconds,
                    lifetime, infinite, hideNewest, trail.isEmitting());
        }

        matrices.pop();
    }

    private static void renderWing(VertexConsumer consumer, Matrix4f matrix, Vec3d cameraPos,
                                   List<ElytraTrailManager.TrailSegment> segments, Vec3d head,
                                   long currentTick, float tickDelta,
                                   int red, int green, int blue, TrailStyle style,
                                   TrailColorMode colorMode, int[] gradientColors, double timeSeconds,
                                   double lifetime, boolean infinite, boolean hideNewest,
                                   boolean emitting) {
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

            drawRibbon(consumer, matrix, cameraPos, renderPoints, red, green, blue,
                    colorMode, gradientColors, timeSeconds, lifetime, infinite, style, hideNewest);
        }
    }

    private static void drawRibbon(VertexConsumer consumer, Matrix4f matrix, Vec3d cameraPos,
                                   List<RenderPoint> points, int red, int green, int blue,
                                   TrailColorMode colorMode, int[] gradientColors, double timeSeconds,
                                   double lifetime, boolean infinite, TrailStyle style, boolean hideNewest) {
        int count = points.size();
        if (count < 2) {
            return;
        }

        boolean glow = style == TrailStyle.GLOW;
        double baseHalfWidth = glow ? HALF_WIDTH_GLOW : HALF_WIDTH_SOLID;

        Vec3d[] sides = new Vec3d[count];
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

            Vec3d tangent = computeTangent(points, i);
            if (tangent.lengthSquared() < EPSILON) {
                valid[i] = false;
                continue;
            }

            Vec3d side = tangent.crossProduct(cameraPos.subtract(point.pos));
            if (side.lengthSquared() < EPSILON) {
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
            if (p1.pos.subtract(p0.pos).lengthSquared() < EPSILON) {
                continue;
            }

            Vec3d side0 = sides[i].multiply(widths[i]);
            Vec3d side1 = sides[i + 1].multiply(widths[i + 1]);

            Vec3d a = p0.pos.subtract(side0);
            Vec3d b = p1.pos.subtract(side1);
            Vec3d c = p1.pos.add(side1);
            Vec3d d = p0.pos.add(side0);

            putVertex(consumer, matrix, a, reds[i], greens[i], blues[i], alphas[i], 0.0f, 0.0f);
            putVertex(consumer, matrix, b, reds[i + 1], greens[i + 1], blues[i + 1], alphas[i + 1], 0.0f, 1.0f);
            putVertex(consumer, matrix, c, reds[i + 1], greens[i + 1], blues[i + 1], alphas[i + 1], 1.0f, 1.0f);
            putVertex(consumer, matrix, d, reds[i], greens[i], blues[i], alphas[i], 1.0f, 0.0f);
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

    private static Vec3d computeTangent(List<RenderPoint> points, int index) {
        RenderPoint current = points.get(index);
        if (index > 0 && index < points.size() - 1) {
            Vec3d tangent = points.get(index + 1).pos.subtract(points.get(index - 1).pos);
            if (tangent.lengthSquared() >= EPSILON) {
                return tangent;
            }
        }
        if (index < points.size() - 1) {
            Vec3d tangent = points.get(index + 1).pos.subtract(current.pos);
            if (tangent.lengthSquared() >= EPSILON) {
                return tangent;
            }
        }
        if (index > 0) {
            Vec3d tangent = current.pos.subtract(points.get(index - 1).pos);
            if (tangent.lengthSquared() >= EPSILON) {
                return tangent;
            }
        }
        return Vec3d.ZERO;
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

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static double smoothstep(double value) {
        return value * value * (3.0 - 2.0 * value);
    }

    private static final class RenderPoint {
        final Vec3d pos;
        final double ageSeconds;

        RenderPoint(Vec3d pos, double ageSeconds) {
            this.pos = pos;
            this.ageSeconds = ageSeconds;
        }
    }
}
