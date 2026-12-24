package com.tranquoc.trimlight.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tranquoc.trimlight.Trimlight;
import com.tranquoc.trimlight.client.ClientPerks;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
		at = @At("TAIL")
	)
	private void trimlight$extract(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		state.setData(ClientPerks.BURIED, entity.getAttachedOrElse(Trimlight.BURIED, false));
	}

	/** Đụn cát: vẽ người lún xuống cát, chỉ còn hở đầu. */
	@ModifyReturnValue(
		method = "getRenderOffset(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Lnet/minecraft/world/phys/Vec3;",
		at = @At("RETURN")
	)
	private Vec3 trimlight$sink(Vec3 offset, AvatarRenderState state) {
		return Boolean.TRUE.equals(state.getData(ClientPerks.BURIED)) ? offset.add(0.0, -0.95 * state.scale, 0.0) : offset;
	}
}
