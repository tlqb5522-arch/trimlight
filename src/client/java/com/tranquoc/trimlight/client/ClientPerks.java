package com.tranquoc.trimlight.client;

import com.tranquoc.trimlight.TrimCompanions;
import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimKind;
import com.tranquoc.trimlight.TrimlightConfig;
import com.tranquoc.trimlight.network.TrimPayloads;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Phần khả năng chạy ở máy chơi: nhảy lần hai, lượn, nhìn viền, dữ liệu cho HUD. */
public final class ClientPerks {
	public static final RenderStateDataKey<Double> SINK_DEPTH = RenderStateDataKey.create(() -> "trimlight sink depth");

	/** Tốc độ rơi khi lượn và gia tốc theo hướng nhìn. */
	private static final double GLIDE_FALL = -0.12;
	private static final double GLIDE_PUSH = 0.05;

	public static List<Integer> targets = List.of();
	public static @Nullable GlobalPos respawn;

	private static boolean wasJumping;
	private static boolean usedAirJump;
	private static boolean gliding;
	private static int airTicks;
	private static int stillTicks;
	/** Mình hoặc bạn đồng hành đứng gần mặc đủ bộ; xem lại mỗi nửa giây. */
	private static boolean sharedEye;
	public static boolean compass;
	private static Vec3 lastPos = Vec3.ZERO;

	private ClientPerks() {
	}

	public static void reset() {
		targets = List.of();
		respawn = null;
		wasJumping = false;
		usedAirJump = false;
		gliding = false;
		airTicks = 0;
		stillTicks = 0;
		sharedEye = false;
		compass = false;
	}

	public static void clientTick(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		if (player == null) {
			return;
		}
		if (player.tickCount % 10 == 0) {
			sharedEye = TrimCompanions.shared(player, TrimKind.EYE) >= 4;
			compass = TrimCompanions.shared(player, TrimKind.WAYFINDER) >= 4;
		}
		boolean still = player.isShiftKeyDown() && lastPos.distanceToSqr(player.position()) < 1.0E-4 && sharedEye;
		stillTicks = still ? stillTicks + 1 : 0;
		lastPos = player.position();
	}

	public static boolean eyeReveals(Entity entity) {
		TrimlightConfig config = TrimlightConfig.get();
		LocalPlayer player = Minecraft.getInstance().player;
		if (stillTicks < config.abilities.eyeStillTicks || player == null || entity == player || !(entity instanceof LivingEntity living) || !living.isAlive()) {
			return false;
		}
		double range = config.abilities.eyeRange;
		return entity.distanceToSqr(player) <= range * range;
	}

	/** Gọi ngay trước khi game tính di chuyển của người chơi trong tick này. */
	public static void moveTick(LocalPlayer player) {
		boolean jump = player.input.keyPresses.jump();
		boolean pressed = jump && !wasJumping;
		wasJumping = jump;
		if (player.onGround()) {
			airTicks = 0;
			usedAirJump = false;
		} else {
			airTicks++;
		}
		boolean free = !player.onGround()
			&& !player.getAbilities().mayfly
			&& !player.isPassenger()
			&& !player.isInWater()
			&& !player.isInLava()
			&& !player.onClimbable()
			&& !player.isFallFlying();

		if (free && pressed && !usedAirJump && airTicks > 2 && TrimCounts.count(player, TrimKind.SPIRE) >= 4) {
			usedAirJump = true;
			Vec3 motion = player.getDeltaMovement();
			player.setDeltaMovement(motion.x, 0.46 + player.getJumpBoostPower(), motion.z);
			player.resetFallDistance();
			send(TrimPayloads.AirJump.INSTANCE);
		}

		boolean falling = gliding || player.fallDistance > 1.5;
		boolean glide = free && jump && falling && player.getDeltaMovement().y < 0 && TrimCounts.count(player, TrimKind.FLOW) >= 4;
		if (glide != gliding) {
			gliding = glide;
			send(new TrimPayloads.Glide(glide));
		}
		if (glide) {
			Vec3 motion = player.getDeltaMovement();
			Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
			player.setDeltaMovement(motion.x + look.x * GLIDE_PUSH, Math.max(motion.y, GLIDE_FALL), motion.z + look.z * GLIDE_PUSH);
			player.resetFallDistance();
		}
	}

	private static void send(CustomPacketPayload payload) {
		if (ClientPlayNetworking.canSend(payload.type())) {
			ClientPlayNetworking.send(payload);
		}
	}
}
