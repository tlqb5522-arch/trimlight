package com.tranquoc.trimlight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tranquoc.trimlight.Trimlight;
import com.tranquoc.trimlight.TrimlightConfig;
import java.util.function.Function;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.client.resources.palette.PalettedTextureManager;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPattern;

/**
 * Lớp sáng của trang trí giáp: vẽ lại đúng hình trang trí, không tính bóng và ánh sáng (như mắt Nhện), độ đậm theo vật liệu.
 * Dùng pipeline có sẵn của game nên Sodium và gói tài nguyên vẫn chạy bình thường.
 */
public final class TrimGlow {
	private static final Identifier NETHERITE_GLOW = Trimlight.id("trim/netherite");
	private static final Function<Identifier, RenderType> GLOW = Util.memoize(
		texture -> RenderType.create(
			"trimlight_glow",
			RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.EYES, stage)))
				.withTexture("Sampler0", texture)
				// Cùng độ lệch với lớp trang trí gốc, nếu không sẽ bị giáp che.
				.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
				.sortOnUpload()
				.createRenderSetup()
		)
	);

	private TrimGlow() {
	}

	public static void submit(
		OrderedSubmitNodeCollector collector,
		Model<Object> model,
		Object state,
		PoseStack poseStack,
		int overlay,
		ArmorTrim trim,
		EquipmentClientInfo.LayerType layerType,
		PalettedTextureManager.Handle handle,
		PalettedTextureManager palettes
	) {
		TrimlightConfig.Glow config = TrimlightConfig.get().glow;
		if (!config.enabled) {
			return;
		}
		float strength = strength(trim.material(), config);
		if (config.fullSetPulse && state instanceof HumanoidRenderState humanoid && isFullSet(humanoid, trim.pattern())) {
			double phase = Util.getMillis() / 50.0 / config.pulseTicks * Math.PI * 2.0;
			strength *= 1.0F - config.pulseDepth * (float) (0.5 - 0.5 * Math.cos(phase));
		}
		int alpha = Math.clamp(Math.round(strength * 255.0F), 0, 255);
		if (alpha == 0) {
			return;
		}
		if (trim.material().is(TrimMaterials.NETHERITE)) {
			// Bảng màu gốc của Netherit gần như đen: lớp sáng dùng bảng màu sáng hơn.
			Identifier texture = trim.pattern().value().assetId().withPath(path -> layerType.trimAssetPrefix() + "/" + path);
			handle = palettes.getOrPrepare(texture, NETHERITE_GLOW);
		}
		collector.submitModel(
			model, state, poseStack, GLOW.apply(handle.textureLocation()), LightCoordsUtil.FULL_BRIGHT, overlay, ARGB.color(alpha, 0xFFFFFF), handle, 0
		);
	}

	private static float strength(Holder<TrimMaterial> material, TrimlightConfig.Glow config) {
		return material.unwrapKey()
			.map(key -> config.strength.get("minecraft".equals(key.identifier().getNamespace()) ? key.identifier().getPath() : key.identifier().toString()))
			.orElse(config.defaultStrength);
	}

	private static boolean isFullSet(HumanoidRenderState state, Holder<TrimPattern> pattern) {
		return has(state.headEquipment, pattern) && has(state.chestEquipment, pattern) && has(state.legsEquipment, pattern) && has(state.feetEquipment, pattern);
	}

	private static boolean has(ItemStack stack, Holder<TrimPattern> pattern) {
		ArmorTrim trim = stack.get(DataComponents.TRIM);
		return trim != null && trim.pattern().equals(pattern);
	}
}
