package com.tranquoc.trimlight.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tranquoc.trimlight.client.TrimGlow;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.client.resources.palette.PalettedTextureManager;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EquipmentLayerRenderer.class)
public abstract class EquipmentLayerRendererMixin {
	@Unique
	private PalettedTextureManager trimlight$palettes;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void trimlight$init(EquipmentAssetManager equipmentAssets, PalettedTextureManager palettedTextures, CallbackInfo ci) {
		trimlight$palettes = palettedTextures;
	}

	/** Lần submitModel thứ hai của renderLayers là lớp trang trí: vẽ thêm một lớp tự sáng đè lên đúng hình đó. */
	@WrapOperation(
		method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V",
			ordinal = 1
		)
	)
	private void trimlight$glow(
		OrderedSubmitNodeCollector ordered,
		Model<Object> model,
		Object state,
		PoseStack poseStack,
		RenderType renderType,
		int light,
		int overlay,
		int color,
		@Nullable UvMapping uv,
		int outline,
		Operation<Void> original,
		@Local(argsOnly = true) SubmitNodeCollector collector,
		@Local(argsOnly = true) EquipmentClientInfo.LayerType layerType,
		@Local(argsOnly = true, ordinal = 2) int order,
		@Local ArmorTrim trim
	) {
		original.call(ordered, model, state, poseStack, renderType, light, overlay, color, uv, outline);
		if (uv instanceof PalettedTextureManager.Handle handle) {
			TrimGlow.submit(collector.order(order + 8), model, state, poseStack, overlay, trim, layerType, handle, trimlight$palettes);
		}
	}
}
