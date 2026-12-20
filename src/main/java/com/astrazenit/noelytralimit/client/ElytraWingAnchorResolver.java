package com.astrazenit.noelytralimit.client;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Calcula la posición world de las puntas de las dos alas de la elytra replicando
 * exactamente la cadena de transformaciones que usa vanilla para renderizar la elytra
 * (pose de planeo, progreso de apertura, pitch de vuelo y ángulos reales de las alas
 * de ElytraFlightController). Así el ancla sigue la animación tanto con las alas
 * abiertas como plegadas/cerradas.
 */
public final class ElytraWingAnchorResolver {
    // Geometría de ElytraEntityModel: pétalos de 10x20x2 unidades con dilatación 1.
    private static final float LEFT_TIP_X = -10.0f / 16.0f;
    private static final float RIGHT_TIP_X = 10.0f / 16.0f;
    private static final float TIP_Y = 20.0f / 16.0f;
    private static final float TIP_Z = 1.0f / 16.0f;
    private static final float WING_PIVOT_X = 5.0f;

    private ElytraWingAnchorResolver() {
    }

    /**
     * @return índice 0 = punta del ala izquierda, índice 1 = punta del ala derecha.
     */
    public static Vec3d[] resolve(AbstractClientPlayerEntity player, float tickDelta) {
        Vec3d pos = player.getLerpedPos(tickDelta);
        float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, player.prevBodyYaw, player.bodyYaw);
        float pitch = player.getLerpedPitch(tickDelta);
        boolean gliding = player.isGliding();

        float glidingTicks = player.getGlidingTicks() + tickDelta;
        float glidingProgress = MathHelper.clamp(glidingTicks * glidingTicks / 100.0f, 0.0f, 1.0f);

        float wingPitch = player.elytraFlightController.leftWingPitch(tickDelta);
        float wingYaw = player.elytraFlightController.leftWingYaw(tickDelta);
        float wingRoll = player.elytraFlightController.leftWingRoll(tickDelta);
        boolean sneaking = player.isInSneakingPose();

        MatrixStack matrices = new MatrixStack();
        matrices.translate(pos.x, pos.y, pos.z);

        // Equivalente a LivingEntityRenderer.setupTransforms + PlayerEntityRenderer.setupTransforms.
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f - bodyYaw));

        if (gliding) {
            if (!player.isUsingRiptide()) {
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(glidingProgress * (-90.0f - pitch)));
            }

            Vec3d look = player.getRotationVec(tickDelta);
            Vec3d velocity = player.lerpVelocity(tickDelta);
            double velocityHorizontal = velocity.horizontalLengthSquared();
            double lookHorizontal = look.horizontalLengthSquared();
            if (velocityHorizontal > 0.0 && lookHorizontal > 0.0) {
                double cos = (velocity.x * look.x + velocity.z * look.z)
                        / Math.sqrt(velocityHorizontal * lookHorizontal);
                cos = Math.max(-1.0, Math.min(1.0, cos));
                double cross = velocity.x * look.z - velocity.z * look.x;
                float flyingRotation = (float) (Math.signum(cross) * Math.acos(cos));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotation(flyingRotation));
            }
        } else {
            float leaningPitch = player.getLeaningPitch(tickDelta);
            if (leaningPitch > 0.0f) {
                float target = player.isTouchingWater() ? -90.0f - pitch : -90.0f;
                float rotation = MathHelper.lerp(leaningPitch, 0.0f, target);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rotation));
                if (player.isSwimming()) {
                    matrices.translate(0.0f, -1.0f, 0.3f);
                }
            }
        }

        matrices.scale(-1.0f, -1.0f, 1.0f);
        matrices.translate(0.0f, -1.501f, 0.0f);

        // ElytraFeatureRenderer añade este desplazamiento antes de dibujar el modelo.
        matrices.translate(0.0f, 0.0f, 0.125f);

        Vec3d leftTip = resolveWingTip(matrices, true, sneaking, wingPitch, wingYaw, wingRoll);
        Vec3d rightTip = resolveWingTip(matrices, false, sneaking, wingPitch, wingYaw, wingRoll);
        return new Vec3d[]{leftTip, rightTip};
    }

    private static Vec3d resolveWingTip(MatrixStack matrices, boolean left, boolean sneaking,
                                        float wingPitch, float wingYaw, float wingRoll) {
        matrices.push();

        float pivotX = left ? WING_PIVOT_X : -WING_PIVOT_X;
        float pivotY = sneaking ? 3.0f : 0.0f;
        matrices.translate(pivotX / 16.0f, pivotY / 16.0f, 0.0f);

        float yaw = left ? wingYaw : -wingYaw;
        float roll = left ? wingRoll : -wingRoll;
        matrices.multiply(new Quaternionf().rotationZYX(roll, yaw, wingPitch));

        Vector3f tip = new Vector3f(left ? LEFT_TIP_X : RIGHT_TIP_X, TIP_Y, TIP_Z);
        matrices.peek().getPositionMatrix().transformPosition(tip);

        matrices.pop();
        return new Vec3d(tip.x, tip.y, tip.z);
    }
}
