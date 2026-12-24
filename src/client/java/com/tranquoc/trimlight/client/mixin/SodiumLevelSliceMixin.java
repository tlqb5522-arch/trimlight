package com.tranquoc.trimlight.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tranquoc.trimlight.client.TrimAura;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Sodium dựng hình khối bằng lớp riêng. Không có Sodium, hoặc Sodium đổi tên hàm, thì bỏ qua. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
public abstract class SodiumLevelSliceMixin {
	@ModifyReturnValue(method = "getBrightness", at = @At("RETURN"), require = 0)
	private int trimlight$light(int light, LightLayer layer, BlockPos pos) {
		return layer == LightLayer.BLOCK ? TrimAura.blockLight(pos, light) : light;
	}
}
