package com.tranquoc.trimlight.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.tranquoc.trimlight.client.SinkView;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	private Entity entity;

	/** Đụn cát: tầm nhìn hạ xuống cùng thân người. */
	@WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V"))
	private void trimlight$sink(Camera camera, double x, double y, double z, Operation<Void> original, @Local(argsOnly = true) float partialTicks) {
		original.call(camera, x, y - SinkView.depth(entity, partialTicks), z);
	}
}
