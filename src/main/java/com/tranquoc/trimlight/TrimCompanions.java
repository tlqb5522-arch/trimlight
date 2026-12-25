package com.tranquoc.trimlight;

import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Chỗ nối với bạn đồng hành (Soulfellow gọi vào đây bằng tên lớp, nên đừng đổi chữ ký).
 * Khả năng chỉ có ích cho người chơi (dấu trên màn hình, trao đổi, dùng Đe...) thì khi bạn đồng hành mặc,
 * chủ đứng gần được hưởng: xem {@link #shared}.
 */
public final class TrimCompanions {
	/** Chủ đứng trong khoảng này (khối) được hưởng nhờ bạn đồng hành của mình. */
	public static final double SHARE_RANGE = 16.0;
	private static final double GLIDE_FALL = -0.12;

	private static @Nullable BiPredicate<LivingEntity, Player> owns;
	private static Predicate<LivingEntity> running = companion -> false;
	private static Predicate<LivingEntity> waiting = companion -> false;

	private TrimCompanions() {
	}

	// ---- Soulfellow gọi ----

	/**
	 * @param ownedBy bạn đồng hành này có phải của người chơi này không (dùng ở cả máy chủ lẫn máy chơi)
	 * @param isRunning đang chạy nhanh (bạn đồng hành không dùng trạng thái chạy của người chơi)
	 * @param isWaiting đang đứng đợi theo lệnh, không bận gì
	 */
	public static void register(BiPredicate<LivingEntity, Player> ownedBy, Predicate<LivingEntity> isRunning, Predicate<LivingEntity> isWaiting) {
		owns = ownedBy;
		running = isRunning;
		waiting = isWaiting;
	}

	/** Rơi từ đâu xuống cũng không đau (Xoắn ốc nhảy lần hai, Làn gió lượn). */
	public static boolean softLanding(LivingEntity companion) {
		return TrimCounts.count(companion, TrimKind.SPIRE) >= 4 || TrimCounts.count(companion, TrimKind.FLOW) >= 4;
	}

	/** Hệ số đói khi di chuyển (Người dò đường). */
	public static float hungerFactor(LivingEntity companion, boolean isRunning) {
		return TrimPerks.wayfinderFactor(companion, isRunning, true);
	}

	/** Hệ số tốc độ đào (Thợ nặn). */
	public static float miningFactor(LivingEntity companion) {
		return 1.0F + TrimlightConfig.get().perPiece.shaperMining * TrimCounts.count(companion, TrimKind.SHAPER);
	}

	/** Với xa thêm mấy khối (Thợ nặn). */
	public static double extraReach(LivingEntity companion) {
		return TrimPerks.shaperReach(TrimCounts.count(companion, TrimKind.SHAPER));
	}

	/** Gọi sau khi bạn đồng hành thu hoạch một khối (Người chăn nuôi). */
	public static void afterHarvest(ServerLevel level, LivingEntity companion, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
		TrimPerks.extraCrop(level, companion, pos, state, blockEntity, tool);
	}

	/** Mẫu trang trí của món này nếu còn bật, để chọn giáp cho đủ bộ; null nếu không có. */
	public static @Nullable String patternOf(ItemStack stack) {
		TrimKind kind = TrimCounts.kindOf(stack);
		return kind == null ? null : kind.id();
	}

	// ---- Trimlight dùng ----

	static boolean isRunning(LivingEntity entity) {
		return entity instanceof Player ? entity.isSprinting() : running.test(entity);
	}

	static boolean isWaiting(LivingEntity companion) {
		return waiting.test(companion);
	}

	/** Chưa nối được (bản Soulfellow cũ) thì coi mọi bạn đồng hành là đồng đội như trước. */
	static boolean isOwner(LivingEntity companion, Player player, boolean unknown) {
		return owns == null ? unknown : owns.test(companion, player);
	}

	static boolean available() {
		return owns != null;
	}

	static @Nullable Player ownerOf(LivingEntity companion) {
		if (owns != null) {
			for (Player player : companion.level().players()) {
				if (owns.test(companion, player)) {
					return player;
				}
			}
		}
		return null;
	}

	/** Số món của người chơi, hoặc của bạn đồng hành mình đứng gần nếu nhiều hơn. */
	public static int shared(@Nullable Player player, TrimKind kind) {
		int best = TrimCounts.count(player, kind);
		if (player == null || owns == null || best >= 4 || !TrimlightConfig.get().enabled(kind)) {
			return best;
		}
		for (LivingEntity companion : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SHARE_RANGE), TrimCounts::isCompanion)) {
			if (companion.isAlive() && owns.test(companion, player)) {
				best = Math.max(best, TrimCounts.count(companion, kind));
			}
		}
		return best;
	}

	/** Xoắn ốc, Làn gió: bạn đồng hành không có phím Nhảy nên tự dùng khi rơi. */
	static void tickFall(LivingEntity companion, ServerLevel level, TrimState state, int spire, int flow) {
		if (spire < 4 && flow < 4) {
			return;
		}
		var motion = companion.getDeltaMovement();
		if (companion.onGround() || motion.y >= 0.0 || companion.isInWater() || companion.isInLava() || companion.isPassenger() || companion.onClimbable()) {
			state.gliding = false;
			return;
		}
		if (flow >= 4) {
			if (companion.fallDistance > 1.5) {
				state.gliding = true;
				companion.setDeltaMovement(motion.x, Math.max(motion.y, GLIDE_FALL), motion.z);
				companion.resetFallDistance();
			}
			return;
		}
		// Chờ tới sát đất mới nhảy, để đoạn rơi còn lại không quá 3 khối
		if (!state.usedAirJump && companion.fallDistance > 3.0) {
			double ahead = Math.max(1.5, 0.3 - motion.y * 1.1);
			if (!level.noCollision(companion, companion.getBoundingBox().expandTowards(0.0, -ahead, 0.0))) {
				companion.setDeltaMovement(motion.x, 0.46, motion.z);
				TrimPerks.airJumpEffects(companion, level, state);
			}
		}
	}
}
