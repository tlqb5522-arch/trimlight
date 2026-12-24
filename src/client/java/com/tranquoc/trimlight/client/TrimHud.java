package com.tranquoc.trimlight.client;

import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimKind;
import com.tranquoc.trimlight.TrimlightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

public final class TrimHud {
	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
	private static final int SENTRY_RADIUS = 34;
	private static final int SENTRY_COLOR = 0xE0FF4030;

	private TrimHud() {
	}

	public static void extract(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null || player.isSpectator()) {
			return;
		}
		TrimlightConfig.Hud config = TrimlightConfig.get().hud;
		if (config.sentryArrows && !ClientPerks.targets.isEmpty() && minecraft.options.getCameraType().isFirstPerson()) {
			for (int id : ClientPerks.targets) {
				Entity entity = player.level().getEntity(id);
				if (entity != null) {
					sentryArrow(graphics, angleTo(player, entity.getX(), entity.getZ()));
				}
			}
		}
		if (config.wayfinderCompass && TrimCounts.count(player, TrimKind.WAYFINDER) >= 4) {
			int y = graphics.guiHeight() - 12;
			GlobalPos death = player.getLastDeathLocation().orElse(null);
			y = compassLine(graphics, minecraft, player, death, "hud.trimlight.death", 0xFFFF9A8A, y);
			compassLine(graphics, minecraft, player, ClientPerks.respawn, "hud.trimlight.respawn", 0xFFA8F0B0, y);
		}
	}

	/** Góc từ hướng nhìn tới một điểm, theo độ: 0 = trước mặt, 90 = bên phải. */
	private static float angleTo(LocalPlayer player, double x, double z) {
		double yaw = Math.toDegrees(Math.atan2(-(x - player.getX()), z - player.getZ()));
		return Mth.wrapDegrees((float) yaw - player.getYRot());
	}

	private static void sentryArrow(GuiGraphicsExtractor graphics, float angle) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(graphics.guiWidth() / 2.0F, graphics.guiHeight() / 2.0F);
		graphics.pose().rotate((float) Math.toRadians(angle));
		for (int row = 0; row < 4; row++) {
			graphics.fill(-row - 1, -SENTRY_RADIUS + row, row + 1, -SENTRY_RADIUS + row + 1, SENTRY_COLOR);
		}
		graphics.pose().popMatrix();
	}

	private static int compassLine(GuiGraphicsExtractor graphics, Minecraft minecraft, LocalPlayer player, @Nullable GlobalPos target, String key, int color, int y) {
		if (target == null || !target.dimension().equals(player.level().dimension())) {
			return y;
		}
		double x = target.pos().getX() + 0.5;
		double z = target.pos().getZ() + 0.5;
		int arrow = Math.floorMod(Math.round(angleTo(player, x, z) / 45.0F), 8);
		int distance = (int) Math.sqrt(player.distanceToSqr(x, target.pos().getY(), z));
		graphics.text(minecraft.font, Component.translatable(key, ARROWS[arrow], distance), 4, y, color);
		return y - 11;
	}
}
