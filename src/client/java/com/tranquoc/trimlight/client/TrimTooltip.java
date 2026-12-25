package com.tranquoc.trimlight.client;

import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimKind;
import com.tranquoc.trimlight.TrimlightConfig;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.jspecify.annotations.Nullable;

/** Chú thích khả năng trên giáp có trang trí và trên mẫu rèn. */
public final class TrimTooltip {
	private static final String TEMPLATE_SUFFIX = "_armor_trim_smithing_template";

	private TrimTooltip() {
	}

	public static void append(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines) {
		TrimKind kind = kindOf(stack);
		if (kind == null || !TrimlightConfig.get().enabled(kind)) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		int worn = TrimCounts.count(minecraft.player, kind);
		lines.add(Component.translatable("tooltip.trimlight.title", Component.translatable("tooltip.trimlight." + kind.id()), worn).withStyle(ChatFormatting.AQUA));
		if (!minecraft.hasShiftDown()) {
			lines.add(Component.translatable("tooltip.trimlight.shift").withStyle(ChatFormatting.DARK_GRAY));
			return;
		}
		line(lines, kind, "piece", worn >= 1);
		line(lines, kind, "two", worn >= 2);
		line(lines, kind, "four", worn >= 4);
		// Có Soulfellow: mẫu nào bạn đồng hành dùng khác người chơi thì ghi thêm
		if (FabricLoader.getInstance().isModLoaded("soulfellow") && Language.getInstance().has("tooltip.trimlight." + kind.id() + ".companion")) {
			line(lines, kind, "companion", false);
		}
	}

	/** Dòng dài được tách bằng dấu | trong file ngôn ngữ. */
	private static void line(List<Component> lines, TrimKind kind, String tier, boolean active) {
		ChatFormatting color = active ? ChatFormatting.GOLD : ChatFormatting.GRAY;
		String[] parts = Component.translatable("tooltip.trimlight." + kind.id() + "." + tier).getString().split("\\|");
		lines.add(Component.translatable("tooltip.trimlight." + tier, parts[0].trim()).withStyle(color));
		for (int i = 1; i < parts.length; i++) {
			lines.add(Component.literal("   " + parts[i].trim()).withStyle(color));
		}
	}

	private static @Nullable TrimKind kindOf(ItemStack stack) {
		ArmorTrim trim = stack.get(DataComponents.TRIM);
		if (trim != null) {
			return TrimKind.of(trim.pattern());
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		if (id.getNamespace().equals("minecraft") && id.getPath().endsWith(TEMPLATE_SUFFIX)) {
			String name = id.getPath().substring(0, id.getPath().length() - TEMPLATE_SUFFIX.length());
			for (TrimKind kind : TrimKind.ALL) {
				if (kind.id().equals(name)) {
					return kind;
				}
			}
		}
		return null;
	}
}
