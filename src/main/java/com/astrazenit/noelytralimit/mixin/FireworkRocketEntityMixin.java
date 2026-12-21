package com.astrazenit.noelytralimit.mixin;

import com.astrazenit.noelytralimit.BoostState;
import com.astrazenit.noelytralimit.NoElytraLimit;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketEntityMixin {

    @Shadow private LivingEntity shooter;

    @Inject(
            method = "<init>(Lnet/minecraft/world/World;Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/LivingEntity;)V",
            at = @At("TAIL")
    )
    private void onLaunch(World world, ItemStack stack, LivingEntity stuckTo, CallbackInfo ci) {
        // Si el mod está apagado, no acumulamos boosts.
        if (!NoElytraLimit.ENABLED) return;

        if (stuckTo instanceof PlayerEntity player && player.isFallFlying()) {
            BoostState.increaseMax(player.getUuid(), NoElytraLimit.ROCKET_MULTIPLIER, NoElytraLimit.MAX_SPEED);
        }
    }

    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 1.5))
    private double raiseTarget(double original) {
        // Si el mod está apagado, devolvemos el valor vanilla (1.5).
        if (!NoElytraLimit.ENABLED) return original;

        if (!(this.shooter instanceof PlayerEntity player) || !player.isFallFlying()) {
            return original;
        }

        double currentMax = BoostState.getCurrentMax(player.getUuid());
        double target = currentMax / 20.0;

        return Math.max(original, target);
    }
}