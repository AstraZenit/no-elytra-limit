package com.astrazenit.noelytralimit.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Calcula la posición world de las puntas de las dos alas de la elytra replicando
 * exactamente la cadena de transformaciones que usa vanilla para renderizar la elytra
 * (pose de planeo, progreso de apertura, pitch de vuelo y ángulos reales de las alas
 * de ElytraAnimationState). Así el ancla sigue la animación tanto con las alas
 * abiertas como plegadas/cerradas.
 */
public final class ElytraWingAnchorResolver {
    // Geometría de ElytraModel: pétalos de 10x20x2 unidades con dilatación 1.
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
    public static Vec3[] resolve(AbstractClientPlayer player, float tickDelta) {
        Vec3 pos = player.getPosition(tickDelta);
        float bodyYaw = Mth.rotLerp(tickDelta, player.yBodyRotO, player.yBodyRot);
        float pitch = player.getXRot(tickDelta);
        boolean gliding = player.isFallFlying();

        float glidingTicks = player.getFallFlyingTicks() + tickDelta;
        float glidingProgress = Mth.clamp(glidingTicks * glidingTicks / 100.0f, 0.0f, 1.0f);

        float wingPitch = player.elytraAnimationState.getRotX(tickDelta);
        float wingYaw = player.elytraAnimationState.getRotY(tickDelta);
        float wingRoll = player.elytraAnimationState.getRotZ(tickDelta);
        boolean sneaking = player.isCrouching();

        PoseStack matrices = new PoseStack();
        matrices.translate(pos.x, pos.y, pos.z);

        // Equivalente a LivingEntityRenderer.setupTransforms + AvatarRenderer.setupTransforms.
        matrices.mulPose(Axis.YP.rotationDegrees(180.0f - bodyYaw));

        if (gliding) {
            if (!player.isAutoSpinAttack()) {
                matrices.mulPose(Axis.XP.rotationDegrees(glidingProgress * (-90.0f - pitch)));
            }

            Vec3 look = player.getViewVector(tickDelta);
            Vec3 velocity = player.avatarState().deltaMovementOnPreviousTick()
                    .lerp(player.getDeltaMovement(), tickDelta);
            double velocityHorizontal = velocity.horizontalDistanceSqr();
            double lookHorizontal = look.horizontalDistanceSqr();
            if (velocityHorizontal > 0.0 && lookHorizontal > 0.0) {
                double cos = (velocity.x * look.x + velocity.z * look.z)
                        / Math.sqrt(velocityHorizontal * lookHorizontal);
                cos = Math.max(-1.0, Math.min(1.0, cos));
                double cross = velocity.x * look.z - velocity.z * look.x;
                float flyingRotation = (float) (Math.signum(cross) * Math.acos(cos));
                matrices.mulPose(Axis.YP.rotation(flyingRotation));
            }
        } else {
            float leaningPitch = player.getSwimAmount(tickDelta);
            if (leaningPitch > 0.0f) {
                float target = player.isInWater() ? -90.0f - pitch : -90.0f;
                float rotation = Mth.lerp(leaningPitch, 0.0f, target);
                matrices.mulPose(Axis.XP.rotationDegrees(rotation));
                if (player.isVisuallySwimming()) {
                    matrices.translate(0.0f, -1.0f, 0.3f);
                }
            }
        }

        matrices.scale(-1.0f, -1.0f, 1.0f);
        matrices.translate(0.0f, -1.501f, 0.0f);

        // WingsLayer añade este desplazamiento antes de dibujar el modelo.
        matrices.translate(0.0f, 0.0f, 0.125f);

        Vec3 leftTip = resolveWingTip(matrices, true, sneaking, wingPitch, wingYaw, wingRoll);
        Vec3 rightTip = resolveWingTip(matrices, false, sneaking, wingPitch, wingYaw, wingRoll);
        return new Vec3[]{leftTip, rightTip};
    }

    private static Vec3 resolveWingTip(PoseStack matrices, boolean left, boolean sneaking,
                                        float wingPitch, float wingYaw, float wingRoll) {
        matrices.pushPose();

        float pivotX = left ? WING_PIVOT_X : -WING_PIVOT_X;
        float pivotY = sneaking ? 3.0f : 0.0f;
        matrices.translate(pivotX / 16.0f, pivotY / 16.0f, 0.0f);

        float yaw = left ? wingYaw : -wingYaw;
        float roll = left ? wingRoll : -wingRoll;
        matrices.mulPose(new Quaternionf().rotationZYX(roll, yaw, wingPitch));

        Vector3f tip = new Vector3f(left ? LEFT_TIP_X : RIGHT_TIP_X, TIP_Y, TIP_Z);
        matrices.last().pose().transformPosition(tip);

        matrices.popPose();
        return new Vec3(tip.x, tip.y, tip.z);
    }
}
