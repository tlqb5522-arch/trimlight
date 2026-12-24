package com.tranquoc.trimlight.client;

import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimlightConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.jspecify.annotations.Nullable;

/**
 * Trang trí giáp chiếu sáng 1 ô quanh người mặc. Chỉ đổi độ sáng lúc máy chơi dựng hình khối: không đặt khối ánh sáng,
 * không đổi ánh sáng thật của thế giới (quái vẫn sinh ra như thường).
 */
public final class TrimAura {
	/** Tâm khối xa hơn khoảng này thì không sáng: đủ 1 ô quanh người, kể cả ô chéo. */
	private static final double RADIUS = 1.9;
	private static final double VIEW_DISTANCE = 48.0;
	/** Người mặc đi được một phần tư khối mới dựng lại, để đỡ nặng máy. */
	private static final double STEP = 4.0;

	/** Đọc từ luồng dựng hình khối nên luôn thay cả mảng, không sửa tại chỗ. */
	private static volatile Light[] lights = new Light[0];
	private static @Nullable ClientLevel lightLevel;

	private TrimAura() {
	}

	private record Light(int entityId, double x, double y, double z, double height, int level) {
		int at(BlockPos pos) {
			double dx = pos.getX() + 0.5 - x;
			double dz = pos.getZ() + 0.5 - z;
			double centerY = pos.getY() + 0.5;
			double dy = centerY - Math.clamp(centerY, y + 0.5, y + Math.max(0.5, height - 0.5));
			double distance = (dx * dx + dy * dy + dz * dz) / (RADIUS * RADIUS);
			return distance >= 1.0 ? 0 : (int) Math.round(level * (1.0 - distance));
		}
	}

	public static void reset() {
		lights = new Light[0];
		lightLevel = null;
	}

	public static void clientTick(Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		if (level == null || minecraft.player == null) {
			reset();
			return;
		}
		if (level != lightLevel) {
			lights = new Light[0];
			lightLevel = level;
		}
		if (level.getGameTime() % 2 != 0) {
			return;
		}
		List<Light> next = new ArrayList<>();
		TrimlightConfig.Glow config = TrimlightConfig.get().glow;
		if (config.enabled && config.lightAround) {
			for (Entity entity : level.entitiesForRendering()) {
				if (TrimCounts.eligible(entity) && !entity.isSpectator() && entity.distanceToSqr(minecraft.player) < VIEW_DISTANCE * VIEW_DISTANCE) {
					Light light = lightOf((LivingEntity) entity, config);
					if (light != null) {
						next.add(light);
					}
				}
			}
		}
		Light[] old = lights;
		Light[] now = next.toArray(Light[]::new);
		if (Arrays.equals(old, now)) {
			return;
		}
		lights = now;
		for (Light light : old) {
			if (!next.contains(light)) {
				rebuild(level, light);
			}
		}
		List<Light> before = List.of(old);
		for (Light light : now) {
			if (!before.contains(light)) {
				rebuild(level, light);
			}
		}
	}

	private static @Nullable Light lightOf(LivingEntity entity, TrimlightConfig.Glow config) {
		float strongest = 0.0F;
		int pieces = 0;
		for (EquipmentSlot slot : TrimCounts.ARMOR) {
			ArmorTrim trim = entity.getItemBySlot(slot).get(DataComponents.TRIM);
			if (trim != null) {
				strongest = Math.max(strongest, TrimGlow.strength(trim.material(), config));
				pieces++;
			}
		}
		int level = Math.clamp(Math.round(strongest * config.lightLevel * (0.4F + 0.15F * pieces)), 0, 15);
		BlockPos pos = entity.blockPosition();
		// Chỗ đã đủ sáng (ban ngày, cạnh đuốc) thì khỏi chiếu, đỡ phải dựng lại khối.
		if (pieces == 0 || level == 0 || entity.level().getMaxLocalRawBrightness(pos) >= level) {
			return null;
		}
		return new Light(entity.getId(), snap(entity.getX()), snap(entity.getY()), snap(entity.getZ()), entity.getBbHeight(), level);
	}

	private static double snap(double value) {
		return Math.round(value * STEP) / STEP;
	}

	private static void rebuild(ClientLevel level, Light light) {
		// 2 khối quanh người + 1 khối cho bóng mềm ở mép.
		level.setSectionRangeDirty(
			section(light.x - 3), section(light.y - 3), section(light.z - 3),
			section(light.x + 3), section(light.y + light.height + 3), section(light.z + 3)
		);
	}

	private static int section(double coordinate) {
		return (int) Math.floor(coordinate) >> 4;
	}

	/** Độ sáng khối sau khi cộng ánh sáng của trang trí giáp. */
	public static int blockLight(BlockPos pos, int original) {
		int result = original;
		for (Light light : lights) {
			result = Math.max(result, light.at(pos));
		}
		return result;
	}

	/** Thực thể đứng cạnh cũng được chiếu; người mặc thì không, để lớp trang trí vẫn nổi trên giáp. */
	public static int entityLight(Entity entity, BlockPos pos, int original) {
		int result = original;
		for (Light light : lights) {
			if (light.entityId != entity.getId()) {
				result = Math.max(result, light.at(pos));
			}
		}
		return result;
	}
}
