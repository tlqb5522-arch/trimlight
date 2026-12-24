package com.tranquoc.trimlight.mixin;

import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.level.block.entity.SculkSensorBlockEntity$VibrationUser")
public abstract class SculkVibrationUserMixin {
	@Inject(method = "canReceiveVibration", at = @At("HEAD"), cancellable = true)
	private void trimlight$quiet(ServerLevel level, BlockPos pos, Holder<GameEvent> event, GameEvent.@Nullable Context context, CallbackInfoReturnable<Boolean> cir) {
		if (context != null && TrimCounts.count(context.sourceEntity(), TrimKind.SILENCE) >= 2) {
			cir.setReturnValue(false);
		}
	}
}
