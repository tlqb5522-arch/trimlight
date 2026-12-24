package com.tranquoc.trimlight.client.mixin;

import com.tranquoc.trimlight.client.ClientPerks;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	@Inject(
		method = "aiStep",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;aiStep()V")
	)
	private void trimlight$jumpPerks(CallbackInfo ci) {
		ClientPerks.moveTick((LocalPlayer) (Object) this);
	}
}
