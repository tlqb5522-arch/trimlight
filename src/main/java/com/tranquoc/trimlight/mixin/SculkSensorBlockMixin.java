package com.tranquoc.trimlight.mixin;

import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimKind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SculkSensorBlock.class)
public abstract class SculkSensorBlockMixin {
	@Inject(method = "stepOn", at = @At("HEAD"), cancellable = true)
	private void trimlight$quietStep(Level level, BlockPos pos, BlockState onState, Entity entity, CallbackInfo ci) {
		if (TrimCounts.count(entity, TrimKind.SILENCE) >= 2) {
			ci.cancel();
		}
	}
}
