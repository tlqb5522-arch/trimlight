package com.tranquoc.trimlight;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.jspecify.annotations.Nullable;

/** Đếm số món giáp cùng mẫu trang trí đang mặc. */
public final class TrimCounts {
	public static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private TrimCounts() {
	}

	/** Người chơi và bạn đồng hành Soulfellow được hưởng khả năng. */
	public static boolean eligible(@Nullable Entity entity) {
		return entity instanceof Player || isCompanion(entity);
	}

	public static boolean isCompanion(@Nullable Entity entity) {
		return entity instanceof LivingEntity
			&& "soulfellow".equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace());
	}

	public static int count(@Nullable Entity entity, TrimKind kind) {
		if (!eligible(entity) || !TrimlightConfig.get().enabled(kind)) {
			return 0;
		}
		LivingEntity living = (LivingEntity) entity;
		int count = 0;
		for (EquipmentSlot slot : ARMOR) {
			ArmorTrim trim = living.getItemBySlot(slot).get(DataComponents.TRIM);
			if (trim != null && trim.pattern().is(kind.key())) {
				count++;
			}
		}
		return count;
	}

	/** Mẫu của món giáp này nếu khả năng còn bật. */
	public static @Nullable TrimKind kindOf(ItemStack stack) {
		ArmorTrim trim = stack.get(DataComponents.TRIM);
		TrimKind kind = trim == null ? null : TrimKind.of(trim.pattern());
		return kind != null && TrimlightConfig.get().enabled(kind) ? kind : null;
	}

	/** Số món của mọi mẫu, theo thứ tự {@link TrimKind#ordinal()}; null nếu không có món nào. */
	public static int @Nullable [] all(LivingEntity entity) {
		int[] counts = null;
		for (EquipmentSlot slot : ARMOR) {
			TrimKind kind = kindOf(entity.getItemBySlot(slot));
			if (kind != null) {
				if (counts == null) {
					counts = new int[TrimKind.ALL.length];
				}
				counts[kind.ordinal()]++;
			}
		}
		return counts;
	}
}
