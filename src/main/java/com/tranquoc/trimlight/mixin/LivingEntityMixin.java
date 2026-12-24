package com.tranquoc.trimlight.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tranquoc.trimlight.TrimPerks;
import com.tranquoc.trimlight.TrimState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements TrimState.Holder {
	@Shadow
	protected ItemStack useItem;

	@Unique
	private @Nullable TrimState trimlight$state;

	@Override
	public TrimState trimlight$state() {
		if (trimlight$state == null) {
			trimlight$state = new TrimState();
		}
		return trimlight$state;
	}

	@Inject(method = "baseTick", at = @At("TAIL"))
	private void trimlight$tick(CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.level() instanceof ServerLevel level) {
			TrimPerks.tick(self, level);
		} else if (self instanceof Player player) {
			TrimPerks.tickSinkAnimation(player);
		}
	}

	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float trimlight$damage(float damage, ServerLevel level, DamageSource source) {
		return TrimPerks.modifyDamage((LivingEntity) (Object) this, source, damage);
	}

	@Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
	private void trimlight$immune(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
		if (TrimPerks.isImmune((LivingEntity) (Object) this, effect.getEffect())) {
			cir.setReturnValue(false);
		}
	}

	@ModifyVariable(
		method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
		at = @At("HEAD"),
		argsOnly = true
	)
	private MobEffectInstance trimlight$scaleEffect(MobEffectInstance effect) {
		return TrimPerks.scaleEffect((LivingEntity) (Object) this, effect);
	}

	@Inject(method = "canAttack", at = @At("HEAD"), cancellable = true)
	private void trimlight$peaceful(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
		if (TrimPerks.isPeacefulTo((LivingEntity) (Object) this, target)) {
			cir.setReturnValue(false);
		}
	}

	@ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
	private double trimlight$visibility(double visibility) {
		return TrimPerks.modifyVisibility((LivingEntity) (Object) this, visibility);
	}

	@ModifyReturnValue(method = "isImmobile", at = @At("RETURN"))
	private boolean trimlight$stunned(boolean immobile) {
		return immobile || TrimPerks.isStunned((LivingEntity) (Object) this);
	}

	/** Leo 0,2 mỗi tick trừ trọng lực còn khoảng 0,118; 0,32 cho đúng gấp đôi. */
	@ModifyReturnValue(method = "handleRelativeFrictionAndCalculateMovement", at = @At("RETURN"))
	private Vec3 trimlight$climb(Vec3 movement) {
		return movement.y == 0.2 && TrimPerks.climbsVinesFast((LivingEntity) (Object) this) ? new Vec3(movement.x, 0.32, movement.z) : movement;
	}

	@Inject(
		method = "completeUsingItem",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;")
	)
	private void trimlight$shareMeal(CallbackInfo ci) {
		TrimPerks.shareMeal((LivingEntity) (Object) this, useItem);
	}
}
