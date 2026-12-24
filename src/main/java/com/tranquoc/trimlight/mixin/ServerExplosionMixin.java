package com.tranquoc.trimlight.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimKind;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ServerExplosion;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
	@Shadow
	@Final
	private @Nullable Entity source;

	/** Làn gió: Cầu gió của người khác và của Quỷ gió không hất được; Cầu gió tự ném vẫn dùng để nhảy. */
	@WrapOperation(
		method = "hurtEntities",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/ExplosionDamageCalculator;getKnockbackMultiplier(Lnet/minecraft/world/entity/Entity;)F")
	)
	private float trimlight$windCharge(ExplosionDamageCalculator calculator, Entity entity, Operation<Float> original) {
		if (source instanceof AbstractWindCharge charge && charge.getOwner() != entity && TrimCounts.count(entity, TrimKind.FLOW) >= 2) {
			return 0.0F;
		}
		return original.call(calculator, entity);
	}
}
