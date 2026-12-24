package com.tranquoc.trimlight.mixin;

import com.tranquoc.trimlight.TrimPerks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Animal.class)
public abstract class AnimalMixin {
	/** Trước khi game xóa người cho ăn (loveCause). */
	@Inject(
		method = "spawnChildFromBreeding",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Animal;finalizeSpawnChildFromBreeding(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/animal/Animal;Lnet/minecraft/world/entity/AgeableMob;)V")
	)
	private void trimlight$twins(ServerLevel level, Animal partner, CallbackInfo ci) {
		TrimPerks.maybeTwins((Animal) (Object) this, partner, level);
	}
}
