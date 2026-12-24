package com.tranquoc.trimlight.mixin;

import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimKind;
import com.tranquoc.trimlight.TrimPerks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
	@Inject(method = "makeStuckInBlock", at = @At("HEAD"), cancellable = true)
	private void trimlight$notStuck(BlockState state, Vec3 speedMultiplier, CallbackInfo ci) {
		if (TrimPerks.ignoresStuck((Entity) (Object) this, state)) {
			ci.cancel();
		}
	}

	/** Bu lông: sét không gây sát thương và không làm bốc cháy. */
	@Inject(method = "thunderHit", at = @At("HEAD"), cancellable = true)
	private void trimlight$lightning(ServerLevel level, LightningBolt lightningBolt, CallbackInfo ci) {
		if (TrimCounts.count((Entity) (Object) this, TrimKind.BOLT) >= 2) {
			ci.cancel();
		}
	}
}
