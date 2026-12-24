package com.tranquoc.trimlight.client.mixin;

import com.tranquoc.trimlight.client.TrimAura;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Game dùng getBrightness mặc định của BlockAndLightGetter; thêm bản riêng cho lúc dựng hình khối. */
@Mixin(RenderSectionRegion.class)
public abstract class RenderSectionRegionMixin {
	@Shadow
	public abstract LevelLightEngine getLightEngine();

	public int getBrightness(LightLayer layer, BlockPos pos) {
		int light = getLightEngine().getLayerListener(layer).getLightValue(pos);
		return layer == LightLayer.BLOCK ? TrimAura.blockLight(pos, light) : light;
	}
}
