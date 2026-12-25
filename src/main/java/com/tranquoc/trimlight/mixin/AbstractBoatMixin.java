package com.tranquoc.trimlight.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimKind;
import com.tranquoc.trimlight.TrimlightConfig;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractBoat.class)
public abstract class AbstractBoatMixin {
	@ModifyExpressionValue(method = "controlBoat", at = @At(value = "CONSTANT", args = "floatValue=0.04F"))
	private float trimlight$row(float acceleration) {
		// Người chèo hoặc người ngồi cùng (bạn đồng hành) mặc đều được
		boolean coast = ((AbstractBoat) (Object) this).getPassengers().stream().anyMatch(rider -> TrimCounts.count(rider, TrimKind.COAST) >= 2);
		return coast ? acceleration * (1.0F + TrimlightConfig.get().abilities.coastBoat) : acceleration;
	}
}
