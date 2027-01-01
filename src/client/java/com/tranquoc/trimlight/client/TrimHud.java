package com.tranquoc.trimlight.client;

import com.tranquoc.trimlight.TrimlightConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

public final class TrimHud {
	/** Swift Tweaks vẽ hàng giáp bên trái thanh công cụ: màn hình hẹp thì la bàn nhường chỗ, nằm phía trên. */
	private static final boolean ARMOR_ROW = FabricLoader.getInstance().isModLoaded("swifttweaks");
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
		if (config.wayfinderCompass && ClientPerks.compass) {
			int y = graphics.guiHeight() - (ARMOR_ROW && graphics.guiWidth() < 620 ? 31 : 12);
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

	/** Mũi tên vẽ bằng hình, xoay đúng góc. Ký tự mũi tên chéo thì mỗi phông chữ một cỡ. */
	private static void compassArrow(GuiGraphicsExtractor graphics, int x, int y, float angle, int color) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().rotate((float) Math.toRadians(angle));
		for (int row = 0; row < 8; row++) {
			int half = row / 2 + 1;
			int notch = Math.max(0, row - 5); // khuyết ở đuôi cho ra dáng mũi tên
			graphics.fill(-half, row - 4, -notch, row - 3, color);
			graphics.fill(notch, row - 4, half, row - 3, color);
		}
		graphics.pose().popMatrix();
	}

	private static int compassLine(GuiGraphicsExtractor graphics, Minecraft minecraft, LocalPlayer player, @Nullable GlobalPos target, String key, int color, int y) {
		if (target == null || !target.dimension().equals(player.level().dimension())) {
			return y;
		}
		double x = target.pos().getX() + 0.5;
		double z = target.pos().getZ() + 0.5;
		int distance = (int) Math.sqrt(player.distanceToSqr(x, target.pos().getY(), z));
		compassArrow(graphics, 8, y + 4, angleTo(player, x, z), color);
		graphics.text(minecraft.font, Component.translatable(key, distance), 15, y, color);
		return y - 11;
	}
}
