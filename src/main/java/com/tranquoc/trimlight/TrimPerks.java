package com.tranquoc.trimlight;

import com.tranquoc.trimlight.TrimlightConfig.Abilities;
import com.tranquoc.trimlight.TrimlightConfig.PerPiece;
import com.tranquoc.trimlight.network.TrimPayloads;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Khả năng của 18 mẫu trang trí giáp (phần chạy ở máy chủ và phần dùng chung). */
public final class TrimPerks {
	/** Đứng yên bao lâu thì bắt đầu lún (tick). */
	private static final int SINK_DELAY = 5;

	private TrimPerks() {
	}

	private static Abilities abilities() {
		return TrimlightConfig.get().abilities;
	}

	private static PerPiece perPiece() {
		return TrimlightConfig.get().perPiece;
	}

	private static int count(@Nullable Entity entity, TrimKind kind) {
		return TrimCounts.count(entity, kind);
	}

	// ---- Mỗi tick ----

	public static void tick(LivingEntity entity, ServerLevel level) {
		if (!TrimCounts.eligible(entity) || !entity.isAlive()) {
			return;
		}
		TrimState state = TrimState.of(entity);
		if (entity instanceof ServerPlayer player) {
			tickShared(player, level, state);
		}
		int[] counts = TrimCounts.all(entity);
		if (counts == null) {
			if (!state.active) {
				return;
			}
			counts = new int[TrimKind.ALL.length];
		}
		state.active = false;
		for (int count : counts) {
			state.active |= count > 0;
		}

		updateAttributes(entity, counts);
		clearImmuneEffects(entity, counts);

		long now = level.getGameTime();
		if (entity.onGround()) {
			state.usedAirJump = false;
			state.gliding = false;
		}
		tickDune(entity, level, state, counts[TrimKind.DUNE.ordinal()]);
		if (counts[TrimKind.TIDE.ordinal()] >= 4 && now % abilities().tideHealInterval == 0 && entity.isInWaterOrRain()) {
			entity.heal(1.0F);
		}
		if (counts[TrimKind.WARD.ordinal()] >= 4) {
			tickWard(entity, level, state, now);
		}
		if (counts[TrimKind.RAISER.ordinal()] >= 2 && now % 20 == 0) {
			growBabies(entity, level);
		}
		if (counts[TrimKind.HOST.ordinal()] >= 2 && now % abilities().hostHealInterval == 0) {
			for (LivingEntity ally : allies(entity, level)) {
				if (!(ally instanceof Player)) {
					ally.heal(1.0F);
				}
			}
		}
		if (!(entity instanceof Player)) {
			TrimCompanions.tickFall(entity, level, state, counts[TrimKind.SPIRE.ordinal()], counts[TrimKind.FLOW.ordinal()]);
		}
		tickFlow(entity, level, state, counts[TrimKind.FLOW.ordinal()], now);
		tickBolt(entity, level, state, counts[TrimKind.BOLT.ordinal()], now);
		state.lastPos = entity.position();
	}

	/** Khả năng hiện trên màn hình người chơi: tự mặc, hoặc bạn đồng hành của mình đứng gần mặc. */
	private static void tickShared(ServerPlayer player, ServerLevel level, TrimState state) {
		if (player.tickCount % 5 == 0) {
			tickSentry(player, level, state, TrimCompanions.shared(player, TrimKind.SENTRY));
		}
		if (player.tickCount % 20 == 0) {
			if (TrimCompanions.shared(player, TrimKind.COAST) >= 4) {
				revealSunkenChests(player, level);
			}
			if (TrimCompanions.shared(player, TrimKind.WAYFINDER) >= 4) {
				sendRespawn(player, level, state);
			}
		}
	}

	private static void updateAttributes(LivingEntity entity, int[] counts) {
		PerPiece p = perPiece();
		boolean onSand = counts[TrimKind.DUNE.ordinal()] > 0 && entity.onGround() && isSand(entity);
		boolean wet = counts[TrimKind.TIDE.ordinal()] > 0 && entity.isInWaterOrRain();
		int shaper = counts[TrimKind.SHAPER.ordinal()];
		float reach = shaperReach(shaper);

		modifier(entity, Attributes.MOVEMENT_SPEED, "dune", onSand ? p.duneSandSpeed * counts[TrimKind.DUNE.ordinal()] : 0, Operation.ADD_MULTIPLIED_TOTAL);
		modifier(entity, Attributes.MOVEMENT_SPEED, "flow", p.flowSpeed * counts[TrimKind.FLOW.ordinal()], Operation.ADD_MULTIPLIED_TOTAL);
		modifier(entity, Attributes.WATER_MOVEMENT_EFFICIENCY, "coast", p.coastSwim * counts[TrimKind.COAST.ordinal()], Operation.ADD_VALUE);
		modifier(entity, Attributes.ATTACK_DAMAGE, "tide", wet ? p.tideWetDamage * counts[TrimKind.TIDE.ordinal()] : 0, Operation.ADD_MULTIPLIED_TOTAL);
		modifier(entity, Attributes.KNOCKBACK_RESISTANCE, "ward", p.wardKnockback * counts[TrimKind.WARD.ordinal()], Operation.ADD_VALUE);
		modifier(entity, Attributes.FALL_DAMAGE_MULTIPLIER, "spire", -p.spireFall * counts[TrimKind.SPIRE.ordinal()], Operation.ADD_MULTIPLIED_TOTAL);
		modifier(entity, Attributes.BLOCK_BREAK_SPEED, "shaper", p.shaperMining * shaper, Operation.ADD_MULTIPLIED_TOTAL);
		modifier(entity, Attributes.BLOCK_INTERACTION_RANGE, "shaper", reach, Operation.ADD_VALUE);
		modifier(entity, Attributes.ATTACK_SPEED, "bolt", p.boltAttackSpeed * counts[TrimKind.BOLT.ordinal()], Operation.ADD_MULTIPLIED_TOTAL);
		// Đang ngồi thì giữ bậc như thường, để vẫn đứng mép khối an toàn.
		boolean step = counts[TrimKind.WAYFINDER.ordinal()] >= 2 && !entity.isShiftKeyDown();
		modifier(entity, Attributes.STEP_HEIGHT, "wayfinder", step ? 0.5 : 0, Operation.ADD_VALUE);
	}

	private static void modifier(LivingEntity entity, Holder<Attribute> attribute, String name, double amount, Operation operation) {
		AttributeInstance instance = entity.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		AttributeModifier old = instance.getModifier(Trimlight.id(name));
		if (amount == 0) {
			if (old != null) {
				instance.removeModifier(Trimlight.id(name));
			}
		} else if (old == null || old.amount() != amount) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(Trimlight.id(name), amount, operation));
		}
	}

	static float shaperReach(int pieces) {
		return pieces >= 4 ? abilities().shaperReachFour : pieces >= 2 ? abilities().shaperReachTwo : 0.0F;
	}

	private static boolean isSand(LivingEntity entity) {
		return entity.level().getBlockState(entity.getOnPos()).is(BlockTags.SAND);
	}

	private static void tickSentry(ServerPlayer player, ServerLevel level, TrimState state, int count) {
		List<Integer> ids = List.of();
		if (count >= 2) {
			ids = new ArrayList<>();
			for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(abilities().sentryRange), mob -> mob.isAlive() && mob.getTarget() == player)) {
				ids.add(mob.getId());
				if (ids.size() >= 32) {
					break;
				}
			}
		}
		if (!ids.equals(state.sentTargets)) {
			state.sentTargets = ids;
			if (ServerPlayNetworking.canSend(player, TrimPayloads.Targets.TYPE)) {
				ServerPlayNetworking.send(player, new TrimPayloads.Targets(ids));
			}
		}
	}

	private static void tickDune(LivingEntity entity, ServerLevel level, TrimState state, int count) {
		boolean still = count >= 4
			&& (entity.isShiftKeyDown() || !(entity instanceof Player) && TrimCompanions.isWaiting(entity))
			&& entity.onGround()
			&& state.lastPos != null
			&& state.lastPos.distanceToSqr(entity.position()) < 1.0E-4
			&& isSand(entity);
		state.stillTicks = still ? state.stillTicks + 1 : 0;
		boolean sinking = still && state.stillTicks >= SINK_DELAY;
		boolean buried = still && state.stillTicks >= abilities().duneBuryTicks;
		if (sinking != state.sinking) {
			state.sinking = sinking;
			entity.setAttached(Trimlight.SINKING, sinking ? Boolean.TRUE : null);
			if (!sinking) {
				sandBurst(entity, level, 20);
			}
		}
		if (sinking && !buried && state.stillTicks % 5 == 0) {
			sandBurst(entity, level, 8);
		}
		state.buried = buried;
		if (buried && state.stillTicks % 10 == 0) {
			for (Mob mob : level.getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(32.0), mob -> mob.getTarget() == entity)) {
				forget(mob);
			}
		}
	}

	private static void sandBurst(LivingEntity entity, ServerLevel level, int count) {
		BlockState sand = level.getBlockState(entity.getOnPos());
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sand), entity.getX(), entity.getY() + 0.1, entity.getZ(), count, 0.35, 0.05, 0.35, 0.05);
		level.playSound(null, entity.blockPosition(), TrimSounds.SAND_SINK, entity.getSoundSource(), 0.5F, 0.7F + level.getRandom().nextFloat() * 0.2F);
	}

	/** Máy chơi: chìm dần trong lúc chờ vùi mình, đứng dậy thì trồi lên nhanh. */
	public static void tickSinkAnimation(LivingEntity entity) {
		TrimState state = TrimState.of(entity);
		state.sinkOld = state.sink;
		if (entity.getAttachedOrElse(Trimlight.SINKING, false)) {
			state.sink = Math.min(1.0F, state.sink + 1.0F / Math.max(1, abilities().duneBuryTicks - SINK_DELAY));
		} else if (state.sink > 0.0F) {
			state.sink = Math.max(0.0F, state.sink - 1.0F / 6.0F);
		}
	}

	private static void forget(Mob mob) {
		mob.setTarget(null);
		mob.setLastHurtByMob(null);
		mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
		mob.getNavigation().stop();
	}

	private static void revealSunkenChests(ServerPlayer player, ServerLevel level) {
		int range = abilities().coastChestRange;
		BlockPos center = player.blockPosition();
		for (int cx = center.getX() - range >> 4; cx <= center.getX() + range >> 4; cx++) {
			for (int cz = center.getZ() - range >> 4; cz <= center.getZ() + range >> 4; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
					BlockPos pos = blockEntity.getBlockPos();
					if (blockEntity instanceof ChestBlockEntity && pos.closerThan(center, range) && isUnderwater(level, pos)) {
						level.sendParticles(player, ParticleTypes.GLOW, true, true, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 6, 0.25, 0.4, 0.25, 0.02);
						level.sendParticles(player, ParticleTypes.END_ROD, true, true, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 2, 0.1, 0.8, 0.1, 0.01);
					}
				}
			}
		}
	}

	private static boolean isUnderwater(ServerLevel level, BlockPos pos) {
		if (level.getFluidState(pos).is(FluidTags.WATER)) {
			return true;
		}
		for (Direction direction : Direction.values()) {
			if (level.getFluidState(pos.relative(direction)).is(FluidTags.WATER)) {
				return true;
			}
		}
		return false;
	}

	private static void tickWard(LivingEntity entity, ServerLevel level, TrimState state, long now) {
		Abilities a = abilities();
		if (now < state.wardReady || entity.getHealth() >= entity.getMaxHealth() * a.wardHealth) {
			return;
		}
		state.wardReady = now + a.wardCooldown;
		int amplifier = Math.max(0, a.wardAbsorptionHearts / 2 - 1);
		entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, amplifier));
		for (Mob mob : level.getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(5.0), mob -> mob instanceof Enemy || mob.getTarget() == entity)) {
			stun(mob, a.wardStunTicks);
		}
		level.sendParticles(ParticleTypes.SCULK_SOUL, entity.getX(), entity.getY() + 0.5, entity.getZ(), 40, 1.5, 0.5, 1.5, 0.05);
		level.playSound(null, entity.blockPosition(), TrimSounds.WARD_SHIELD, entity.getSoundSource(), 1.5F, 1.2F);
	}

	private static void sendRespawn(ServerPlayer player, ServerLevel level, TrimState state) {
		ServerPlayer.RespawnConfig config = player.getRespawnConfig();
		GlobalPos pos = config != null ? config.respawnData().globalPos() : level.getRespawnData().globalPos();
		if (!pos.equals(state.sentRespawn) && ServerPlayNetworking.canSend(player, TrimPayloads.Respawn.TYPE)) {
			state.sentRespawn = pos;
			ServerPlayNetworking.send(player, new TrimPayloads.Respawn(pos));
		}
	}

	public static void growBabies(LivingEntity entity, ServerLevel level) {
		for (Animal baby : level.getEntitiesOfClass(Animal.class, entity.getBoundingBox().inflate(abilities().raiserRange), AgeableMob::canAgeUp)) {
			baby.setAge(Math.min(0, baby.getAge() + 20));
			if (level.getRandom().nextInt(4) == 0) {
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, baby.getX(), baby.getY(0.8), baby.getZ(), 1, 0.2, 0.2, 0.2, 0.0);
			}
		}
	}

	private static void tickFlow(LivingEntity entity, ServerLevel level, TrimState state, int count, long now) {
		if (state.gliding) {
			if (count < 4) {
				state.gliding = false;
				return;
			}
			entity.resetFallDistance();
			if (now % 3 == 0) {
				level.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY(), entity.getZ(), 1, 0.2, 0.0, 0.2, 0.0);
			}
		}
	}

	private static void tickBolt(LivingEntity entity, ServerLevel level, TrimState state, int count, long now) {
		if (count < 4) {
			state.sprintTicks = 0;
			state.chargedUntil = 0;
			return;
		}
		state.sprintTicks = TrimCompanions.isRunning(entity) ? state.sprintTicks + 1 : 0;
		if (state.sprintTicks >= abilities().boltChargeTicks) {
			if (now >= state.chargedUntil) {
				level.playSound(null, entity.blockPosition(), TrimSounds.BOLT_CHARGED, entity.getSoundSource(), 0.15F, 2.0F);
			}
			state.chargedUntil = now + 200;
		}
		if (now < state.chargedUntil && now % 4 == 0) {
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, entity.getX(), entity.getY(0.5), entity.getZ(), 2, 0.3, 0.5, 0.3, 0.05);
		}
	}

	// ---- Tê liệt ----

	public static void stun(LivingEntity target, int ticks) {
		if (target instanceof Mob mob && !mob.is(Trimlight.STUN_IMMUNE)) {
			TrimState state = TrimState.of(mob);
			state.stunnedUntil = Math.max(state.stunnedUntil, mob.level().getGameTime() + ticks);
			mob.getNavigation().stop();
		}
	}

	public static boolean isStunned(LivingEntity entity) {
		return entity instanceof Mob && !entity.level().isClientSide() && entity.level().getGameTime() < TrimState.of(entity).stunnedUntil;
	}

	// ---- Sát thương ----

	public static float modifyDamage(LivingEntity victim, DamageSource source, float damage) {
		PerPiece p = perPiece();
		Entity attacker = source.getEntity();
		if (TrimCounts.eligible(victim)) {
			if (source.getDirectEntity() instanceof AbstractArrow) {
				damage *= 1.0F - p.sentryProjectile * count(victim, TrimKind.SENTRY);
			}
			if (source.is(DamageTypeTags.IS_FIRE)) {
				damage *= 1.0F - p.snoutFire * count(victim, TrimKind.SNOUT);
			}
			boolean poison = attacker == null && source.is(DamageTypes.MAGIC) && victim.hasEffect(MobEffects.POISON);
			if (poison || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH) || source.is(DamageTypes.THORNS)) {
				damage *= 1.0F - p.wildPoisonThorns * count(victim, TrimKind.WILD);
			}
		}
		if (attacker != victim && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && victim.level() instanceof ServerLevel level) {
			damage *= 1.0F - p.hostGuard * hostPieces(victim, level);
		}
		if (attacker != victim && victim instanceof Mob mob && mob instanceof Enemy && count(attacker, TrimKind.SILENCE) >= 4
			&& mob.getTarget() != attacker && mob.getLastHurtByMob() != attacker) {
			damage *= 1.0F + abilities().silenceAmbush;
		}
		return Math.max(0.0F, damage);
	}

	/** Số món Người chủ nhiều nhất trong các đồng đội đứng gần. */
	private static int hostPieces(LivingEntity victim, ServerLevel level) {
		int best = 0;
		if (victim instanceof Player || victim instanceof OwnableEntity || TrimCounts.isCompanion(victim)) {
			double range = abilities().hostRange;
			for (ServerPlayer host : level.players()) {
				if (host.distanceToSqr(victim) <= range * range && isAlly(host, victim)) {
					best = Math.max(best, count(host, TrimKind.HOST));
				}
			}
			if (TrimCompanions.available()) {
				for (LivingEntity host : level.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(range), TrimCounts::isCompanion)) {
					int pieces = count(host, TrimKind.HOST);
					if (pieces > best && isAlly(host, victim)) {
						best = pieces;
					}
				}
			}
		}
		return best;
	}

	public static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
		if (!TrimCounts.eligible(victim) || !(victim.level() instanceof ServerLevel level)) {
			return true;
		}
		if (source.is(DamageTypeTags.IS_LIGHTNING) && count(victim, TrimKind.BOLT) >= 2) {
			return false;
		}
		Entity attacker = source.getEntity();
		if (attacker == null || attacker == victim || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return true;
		}
		TrimState state = TrimState.of(victim);
		long now = level.getGameTime();
		int vex = count(victim, TrimKind.VEX);
		if (vex > 0 && (now < state.phasedUntil || victim.getRandom().nextFloat() < perPiece().vexDodge * vex)) {
			level.sendParticles(ParticleTypes.SMALL_GUST, victim.getX(), victim.getY(0.5), victim.getZ(), 2, 0.3, 0.4, 0.3, 0.0);
			return false;
		}
		if (now >= state.sentryReady && victim.damageCooldownTime <= 10 && count(victim, TrimKind.SENTRY) >= 4 && isBehind(victim, source)) {
			state.sentryReady = now + abilities().sentryBlockCooldown;
			level.playSound(null, victim.blockPosition(), TrimSounds.SENTRY_BLOCK, victim.getSoundSource(), 1.0F, 0.9F);
			level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6), victim.getZ(), 12, 0.3, 0.3, 0.3, 0.2);
			return false;
		}
		return true;
	}

	private static boolean isBehind(LivingEntity victim, DamageSource source) {
		Vec3 from = source.getSourcePosition();
		if (from == null) {
			return false;
		}
		Vec3 toSource = from.subtract(victim.position()).multiply(1.0, 0.0, 1.0);
		Vec3 look = Vec3.directionFromRotation(0.0F, victim.getYHeadRot());
		return toSource.lengthSqr() > 1.0E-4 && look.dot(toSource.normalize()) < -0.2;
	}

	public static void afterDamage(LivingEntity victim, DamageSource source, float taken) {
		if (!(victim.level() instanceof ServerLevel level)) {
			return;
		}
		long now = level.getGameTime();
		Entity attacker = source.getEntity();
		if (TrimCounts.eligible(victim)) {
			TrimState state = TrimState.of(victim);
			state.stillTicks = 0;
			if (taken > 0 && attacker != null && attacker != victim && now >= state.phaseReady && count(victim, TrimKind.VEX) >= 4) {
				state.phasedUntil = now + abilities().vexPhaseTicks;
				state.phaseReady = now + abilities().vexCooldown;
				victim.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, abilities().vexPhaseTicks, 0, false, false));
				level.sendParticles(ParticleTypes.SOUL, victim.getX(), victim.getY(0.5), victim.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
				level.playSound(null, victim.blockPosition(), TrimSounds.VEX_PHASE, victim.getSoundSource(), 0.7F, 1.4F);
			}
		}
		if (attacker instanceof LivingEntity striker && TrimCounts.eligible(striker) && source.getDirectEntity() == striker) {
			TrimState state = TrimState.of(striker);
			state.stillTicks = 0;
			if (now < state.chargedUntil && count(striker, TrimKind.BOLT) >= 4) {
				state.chargedUntil = 0;
				state.sprintTicks = 0;
				stun(victim, abilities().boltStunTicks);
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY(0.5), victim.getZ(), 30, 0.4, 0.6, 0.4, 0.3);
				level.playSound(null, victim.blockPosition(), TrimSounds.BOLT_STRIKE, striker.getSoundSource(), 0.4F, 1.8F);
			}
		}
	}

	// ---- Hiệu ứng ----

	public static boolean isImmune(LivingEntity entity, Holder<MobEffect> effect) {
		TrimKind kind;
		int need = 2;
		if (effect.is(MobEffects.MINING_FATIGUE)) {
			kind = TrimKind.TIDE;
		} else if (effect.is(MobEffects.DARKNESS)) {
			kind = TrimKind.WARD;
		} else if (effect.is(MobEffects.LEVITATION)) {
			kind = TrimKind.SPIRE;
		} else if (effect.is(MobEffects.POISON)) {
			kind = TrimKind.WILD;
			need = 4;
		} else if (effect.is(MobEffects.WITHER)) {
			kind = TrimKind.RIB;
			need = 4;
		} else {
			return false;
		}
		return count(entity, kind) >= need;
	}

	private static void clearImmuneEffects(LivingEntity entity, int[] counts) {
		clear(entity, MobEffects.MINING_FATIGUE, counts[TrimKind.TIDE.ordinal()] >= 2);
		clear(entity, MobEffects.DARKNESS, counts[TrimKind.WARD.ordinal()] >= 2);
		clear(entity, MobEffects.LEVITATION, counts[TrimKind.SPIRE.ordinal()] >= 2);
		clear(entity, MobEffects.POISON, counts[TrimKind.WILD.ordinal()] >= 4);
		clear(entity, MobEffects.WITHER, counts[TrimKind.RIB.ordinal()] >= 4);
	}

	private static void clear(LivingEntity entity, Holder<MobEffect> effect, boolean immune) {
		if (immune && entity.hasEffect(effect)) {
			entity.removeEffect(effect);
		}
	}

	public static MobEffectInstance scaleEffect(LivingEntity entity, MobEffectInstance effect) {
		float scale = 1.0F;
		if (effect.is(MobEffects.WITHER)) {
			int rib = count(entity, TrimKind.RIB);
			scale = (1.0F - perPiece().ribWitherTime * rib) * (rib >= 2 ? 0.5F : 1.0F);
		} else if (effect.is(MobEffects.BLINDNESS) || effect.is(MobEffects.DARKNESS)) {
			scale = 1.0F - perPiece().eyeBlindTime * count(entity, TrimKind.EYE);
		}
		return scale == 1.0F ? effect : effect.withScaledDuration(Math.max(0.0F, scale));
	}

	// ---- Quái ----

	/** Quái không tấn công trước người mặc mẫu này; bị đánh thì vẫn đánh lại. */
	public static boolean isPeacefulTo(LivingEntity mob, LivingEntity target) {
		TrimKind kind;
		int need;
		EntityType<?> type = mob.getType();
		if (type == EntityTypes.SKELETON || type == EntityTypes.WITHER_SKELETON) {
			kind = TrimKind.RIB;
			need = 4;
		} else if (type == EntityTypes.PIGLIN || type == EntityTypes.HOGLIN) {
			kind = TrimKind.SNOUT;
			need = 4;
		} else if (type == EntityTypes.PHANTOM || type == EntityTypes.VEX) {
			kind = TrimKind.VEX;
			need = 2;
		} else if (type == EntityTypes.HUSK) {
			kind = TrimKind.DUNE;
			need = 2;
		} else {
			return false;
		}
		return mob.getLastHurtByMob() != target && count(target, kind) >= need;
	}

	public static double modifyVisibility(LivingEntity entity, double visibility) {
		if (!TrimCounts.eligible(entity)) {
			return visibility;
		}
		if (TrimState.of(entity).buried) {
			return 0.0;
		}
		int silence = count(entity, TrimKind.SILENCE);
		if (silence > 0) {
			visibility *= 1.0 - perPiece().silenceDetection * silence;
			if (silence >= 4) {
				visibility *= abilities().silenceDetection;
			}
		}
		return visibility;
	}

	public static List<ItemStack> modifyBarter(LivingEntity piglin, List<ItemStack> items) {
		Player player = piglin.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_PLAYER).orElse(null);
		if (TrimCompanions.shared(player, TrimKind.SNOUT) < 4 || piglin.getRandom().nextFloat() >= abilities().snoutDoubleBarter) {
			return items;
		}
		List<ItemStack> doubled = new ArrayList<>(items);
		for (ItemStack item : items) {
			doubled.add(item.copy());
		}
		return doubled;
	}

	// ---- Di chuyển, đói, đồ nghề ----

	/** Dây leo các loại (không tính Thang, Giàn giáo). */
	public static boolean climbsVinesFast(LivingEntity entity) {
		if (count(entity, TrimKind.WILD) < 2) {
			return false;
		}
		BlockState state = entity.getInBlockState();
		return state.is(Blocks.VINE) || state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT)
			|| state.is(Blocks.WEEPING_VINES) || state.is(Blocks.WEEPING_VINES_PLANT)
			|| state.is(Blocks.TWISTING_VINES) || state.is(Blocks.TWISTING_VINES_PLANT);
	}

	public static boolean ignoresStuck(Entity entity, BlockState state) {
		return (state.is(Blocks.COBWEB) || state.is(Blocks.SWEET_BERRY_BUSH)) && count(entity, TrimKind.WILD) >= 4;
	}

	public static float modifyExhaustion(Player player, float amount) {
		return amount * wayfinderFactor(player, player.isSprinting(), player.getKnownMovement().horizontalDistanceSqr() > 1.0E-4);
	}

	static float wayfinderFactor(LivingEntity entity, boolean running, boolean moving) {
		int wayfinder = count(entity, TrimKind.WAYFINDER);
		float factor = 1.0F;
		if (running) {
			factor *= 1.0F - perPiece().wayfinderHunger * wayfinder;
		}
		if (wayfinder >= 4 && moving) {
			factor *= 1.0F - abilities().wayfinderHunger;
		}
		return factor;
	}

	public static int modifyAnvilCost(Player player, int cost) {
		return cost > 1 && TrimCompanions.shared(player, TrimKind.SHAPER) >= 4 ? Math.max(1, (int) Math.ceil(cost * (1.0 - abilities().shaperAnvil))) : cost;
	}

	public static void airJump(ServerPlayer player) {
		TrimState state = TrimState.of(player);
		if (state.usedAirJump || player.onGround() || count(player, TrimKind.SPIRE) < 4) {
			return;
		}
		airJumpEffects(player, player.level(), state);
	}

	static void airJumpEffects(LivingEntity entity, ServerLevel level, TrimState state) {
		state.usedAirJump = true;
		entity.resetFallDistance();
		level.sendParticles(ParticleTypes.CLOUD, entity.getX(), entity.getY(), entity.getZ(), 12, 0.3, 0.05, 0.3, 0.02);
		level.playSound(null, entity.blockPosition(), TrimSounds.AIR_JUMP, entity.getSoundSource(), 0.6F, 1.5F);
	}

	public static void glide(ServerPlayer player, boolean gliding) {
		TrimState.of(player).gliding = gliding && !player.onGround() && count(player, TrimKind.FLOW) >= 4;
	}

	// ---- Trồng trọt, chăn nuôi ----

	public static void afterBreak(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
		if (level instanceof ServerLevel serverLevel && !player.hasInfiniteMaterials()) {
			extraCrop(serverLevel, player, pos, state, blockEntity, player.getMainHandItem());
		}
	}

	static void extraCrop(ServerLevel level, LivingEntity farmer, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
		if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
			return;
		}
		int raiser = count(farmer, TrimKind.RAISER);
		if (raiser > 0 && level.getRandom().nextFloat() < perPiece().raiserCrops * raiser) {
			for (ItemStack drop : Block.getDrops(state, level, pos, blockEntity, farmer, tool)) {
				if (!drop.isEmpty()) {
					Block.popResource(level, pos, drop.copyWithCount(1));
					return;
				}
			}
		}
	}

	public static void maybeTwins(Animal parent, Animal partner, ServerLevel level) {
		ServerPlayer cause = parent.getLoveCause() != null ? parent.getLoveCause() : partner.getLoveCause();
		if (TrimCompanions.shared(cause, TrimKind.RAISER) < 4 || level.getRandom().nextFloat() >= abilities().raiserTwins) {
			return;
		}
		AgeableMob twin = parent.getBreedOffspring(level, partner);
		if (twin != null) {
			twin.setBaby(true);
			twin.snapTo(parent.getX(), parent.getY(), parent.getZ(), 0.0F, 0.0F);
			level.addFreshEntityWithPassengers(twin);
		}
	}

	// ---- Người chủ ----

	public static boolean isAlly(LivingEntity host, LivingEntity other) {
		if (host == other) {
			return false;
		}
		if (!(host instanceof Player)) {
			// Bạn đồng hành mặc: chủ, thú đã thuần và bạn đồng hành khác của chủ
			Player owner = TrimCompanions.ownerOf(host);
			return owner != null && (other == owner || !(other instanceof Player) && isAlly(owner, other));
		}
		if (other instanceof Player) {
			return host.getTeam() == null || other.getTeam() == null || host.isAlliedTo(other);
		}
		if (other instanceof OwnableEntity ownable && ownable.getOwnerReference() != null) {
			return ownable.getOwner() == host;
		}
		return TrimCounts.isCompanion(other) && TrimCompanions.isOwner(other, (Player) host, true);
	}

	private static List<LivingEntity> allies(LivingEntity host, ServerLevel level) {
		double range = abilities().hostRange;
		return level.getEntitiesOfClass(LivingEntity.class, host.getBoundingBox().inflate(range), other -> other.isAlive() && isAlly(host, other));
	}

	/** Người chủ ăn / uống xong: đồng đội gần đó hưởng một phần (chỉ hiệu ứng có lợi). */
	public static void shareMeal(LivingEntity host, ItemStack stack) {
		if (stack.isEmpty() || !(host.level() instanceof ServerLevel level) || count(host, TrimKind.HOST) < 4) {
			return;
		}
		FoodProperties food = stack.get(DataComponents.FOOD);
		PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
		Consumable consumable = stack.get(DataComponents.CONSUMABLE);
		if (food == null && (potion == null || consumable == null)) {
			return;
		}
		float share = abilities().hostShare;
		for (LivingEntity ally : allies(host, level)) {
			if (food != null) {
				int nutrition = Math.max(1, Math.round(food.nutrition() * share));
				if (ally instanceof Player player) {
					player.getFoodData().eat(new FoodProperties(nutrition, food.saturation() * share, true));
				} else {
					ally.heal(nutrition);
				}
			}
			if (potion != null) {
				potion.forEachEffect(effect -> share(level, host, ally, effect, share), share);
			}
			if (consumable != null) {
				for (ConsumeEffect consumeEffect : consumable.onConsumeEffects()) {
					if (consumeEffect instanceof ApplyStatusEffectsConsumeEffect apply && level.getRandom().nextFloat() < apply.probability()) {
						for (MobEffectInstance effect : apply.effects()) {
							share(level, host, ally, effect.withScaledDuration(share), share);
						}
					}
				}
			}
			level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY(1.0) + 0.2, ally.getZ(), 2, 0.2, 0.1, 0.2, 0.0);
		}
	}

	private static void share(ServerLevel level, LivingEntity host, LivingEntity ally, MobEffectInstance effect, float share) {
		MobEffect type = effect.getEffect().value();
		if (!type.isBeneficial()) {
			return;
		}
		if (type.isInstantaneous()) {
			type.applyInstantaneousEffect(level, host, host, ally, effect.getAmplifier(), share);
		} else {
			ally.addEffect(effect, host);
		}
	}
}
