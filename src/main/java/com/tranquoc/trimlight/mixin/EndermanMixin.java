package com.tranquoc.trimlight.mixin;

import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimKind;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enderman.class)
public abstract class EndermanMixin {
	@Inject(method = "isBeingStaredBy", at = @At("HEAD"), cancellable = true)
	private void trimlight$stare(Player player, CallbackInfoReturnable<Boolean> cir) {
		if (TrimCounts.count(player, TrimKind.EYE) >= 2) {
			cir.setReturnValue(false);
		}
	}
}
