package com.tranquoc.trimlight.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tranquoc.trimlight.client.ClientPerks;
import com.tranquoc.trimlight.client.SinkView;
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
		state.setData(ClientPerks.SINK_DEPTH, SinkView.depth(entity, partialTicks));
	}

	/** Đụn cát: vẽ người chìm dần xuống cát, cuối cùng chỉ còn hở đầu. */
	@ModifyReturnValue(
		method = "getRenderOffset(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Lnet/minecraft/world/phys/Vec3;",
		at = @At("RETURN")
	)
	private Vec3 trimlight$sink(Vec3 offset, AvatarRenderState state) {
		Double depth = state.getData(ClientPerks.SINK_DEPTH);
		return depth == null || depth == 0.0 ? offset : offset.subtract(0.0, depth, 0.0);
	}
}
