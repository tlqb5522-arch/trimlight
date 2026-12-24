package com.tranquoc.trimlight.mixin;

import com.tranquoc.trimlight.TrimPerks;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Player.class)
public abstract class PlayerMixin {
	@ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
	private float trimlight$exhaustion(float amount) {
		return TrimPerks.modifyExhaustion((Player) (Object) this, amount);
	}
}
