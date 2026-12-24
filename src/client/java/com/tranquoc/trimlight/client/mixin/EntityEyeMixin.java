package com.tranquoc.trimlight.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tranquoc.trimlight.client.SinkView;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class EntityEyeMixin {
	/** Hướng ngắm khớp với camera khi đang vùi mình. */
	@ModifyReturnValue(method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"))
	private Vec3 trimlight$sink(Vec3 position, float partialTicks) {
		double depth = SinkView.depth((Entity) (Object) this, partialTicks);
		return depth == 0.0 ? position : position.subtract(0.0, depth, 0.0);
	}
}
