package com.tranquoc.trimlight.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.client.ClientPerks;
import com.tranquoc.trimlight.client.SinkView;
import com.tranquoc.trimlight.client.TrimAura;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
	@ModifyReturnValue(method = "getBlockLightLevel", at = @At("RETURN"))
	private int trimlight$light(int light, Entity entity, BlockPos pos) {
		return TrimAura.entityLight(entity, pos, light);
	}

	/** Bạn đồng hành vùi mình; người chơi có AvatarRendererMixin riêng. */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V", at = @At("TAIL"))
	private void trimlight$extract(Entity entity, EntityRenderState state, float partialTicks, CallbackInfo ci) {
		if (TrimCounts.isCompanion(entity)) {
			state.setData(ClientPerks.SINK_DEPTH, SinkView.depth(entity, partialTicks));
		}
	}

	@ModifyReturnValue(method = "getRenderOffset(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"))
	private Vec3 trimlight$sink(Vec3 offset, EntityRenderState state) {
		Double depth = state instanceof AvatarRenderState ? null : state.getData(ClientPerks.SINK_DEPTH);
		return depth == null || depth == 0.0 ? offset : offset.subtract(0.0, depth, 0.0);
	}
}
