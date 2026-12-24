package com.tranquoc.trimlight;

import java.util.List;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Trạng thái tạm của một thực thể (không lưu vào thế giới). Các mốc giờ tính theo giờ game. */
public final class TrimState {
	public boolean active;
	public long stunnedUntil;
	public long sentryReady;
	public long wardReady;
	public long phasedUntil;
	public long phaseReady;
	public long chargedUntil;
	public int sprintTicks;
	public int stillTicks;
	public boolean sinking;
	public boolean buried;
	/** Chỉ ở máy chơi: độ lún 0–1 của tick này và tick trước. */
	public float sink;
	public float sinkOld;
	public boolean usedAirJump;
	public boolean gliding;
	public @Nullable Vec3 lastPos;
	public List<Integer> sentTargets = List.of();
	public @Nullable GlobalPos sentRespawn;

	public static TrimState of(LivingEntity entity) {
		return ((Holder) entity).trimlight$state();
	}

	/** Gắn vào LivingEntity bằng mixin. */
	public interface Holder {
		TrimState trimlight$state();
	}
}
