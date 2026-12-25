package com.tranquoc.trimlight.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tranquoc.trimlight.TrimCompanions;
import com.tranquoc.trimlight.TrimKind;
import com.tranquoc.trimlight.TrimPerks;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PiglinAi.class)
public abstract class PiglinAiMixin {
	@Inject(method = "angerNearbyPiglins", at = @At("HEAD"), cancellable = true)
	private static void trimlight$calm(ServerLevel level, Player player, boolean onlyIfTheySeeThePlayer, CallbackInfo ci) {
		if (TrimCompanions.shared(player, TrimKind.SNOUT) >= 2) {
			ci.cancel();
		}
	}

	@ModifyReturnValue(method = "getBarterResponseItems", at = @At("RETURN"))
	private static List<ItemStack> trimlight$barter(List<ItemStack> items, Piglin body) {
		return TrimPerks.modifyBarter(body, items);
	}
}
