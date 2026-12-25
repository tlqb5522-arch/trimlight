package com.tranquoc.trimlight.client;

import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Đụn cát: độ lún của người chơi ở máy chơi, dùng chung cho thân người, camera và hướng ngắm. */
public final class SinkView {
	private static final double DEPTH = 0.95;

	private SinkView() {
	}

	/** Số khối bị hạ xuống lúc này (0 khi không vùi mình). */
	public static double depth(Entity entity, float partialTicks) {
		if (!TrimCounts.eligible(entity) || !entity.level().isClientSide()) {
			return 0.0;
		}
		TrimState state = TrimState.of((LivingEntity) entity);
		if (state.sink == 0.0F && state.sinkOld == 0.0F) {
			return 0.0;
		}
		float progress = Mth.lerp(partialTicks, state.sinkOld, state.sink);
		return DEPTH * ((LivingEntity) entity).getScale() * progress * progress * (3.0F - 2.0F * progress);
	}
}
