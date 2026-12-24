package com.tranquoc.trimlight.test;

import com.tranquoc.trimlight.TrimCounts;
import com.tranquoc.trimlight.TrimKind;
import com.tranquoc.trimlight.TrimPerks;
import com.tranquoc.trimlight.TrimState;
import com.tranquoc.trimlight.TrimlightConfig;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class TrimlightGameTest {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final Item[] ARMOR = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};

	private static Player wear(GameTestHelper helper, TrimKind kind, int pieces) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 pos = helper.absoluteVec(new Vec3(2.5, 1.0, 2.5));
		player.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		var registries = helper.getLevel().registryAccess();
		for (int i = 0; i < pieces; i++) {
			ItemStack stack = new ItemStack(ARMOR[i]);
			stack.set(DataComponents.TRIM, new ArmorTrim(
				registries.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.GOLD),
				registries.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(kind.key())
			));
			player.setItemSlot(SLOTS[i], stack);
		}
		return player;
	}

	private static boolean near(double a, double b) {
		return Math.abs(a - b) < 1.0E-4;
	}

	@GameTest
	public void countsPieces(GameTestHelper helper) {
		for (TrimKind kind : TrimKind.ALL) {
			helper.assertTrue(TrimCounts.count(wear(helper, kind, 3), kind) == 3, "Đếm sai số món: " + kind.id());
		}
		helper.assertTrue(TrimCounts.count(wear(helper, TrimKind.EYE, 4), TrimKind.VEX) == 0, "Mẫu khác không được tính");
		helper.succeed();
	}

	@GameTest
	public void effectImmunity(GameTestHelper helper) {
		immune(helper, TrimKind.TIDE, 2, MobEffects.MINING_FATIGUE);
		immune(helper, TrimKind.WARD, 2, MobEffects.DARKNESS);
		immune(helper, TrimKind.SPIRE, 2, MobEffects.LEVITATION);
		immune(helper, TrimKind.WILD, 4, MobEffects.POISON);
		immune(helper, TrimKind.RIB, 4, MobEffects.WITHER);
		helper.succeed();
	}

	private static void immune(GameTestHelper helper, TrimKind kind, int pieces, Holder<MobEffect> effect) {
		Player worn = wear(helper, kind, pieces);
		worn.addEffect(new MobEffectInstance(effect, 200));
		helper.assertTrue(!worn.hasEffect(effect), kind.id() + ": phải miễn hiệu ứng");
		Player less = wear(helper, kind, pieces - 1);
		less.addEffect(new MobEffectInstance(effect, 200));
		helper.assertTrue(less.hasEffect(effect), kind.id() + ": thiếu món thì không được miễn");
	}

	@GameTest
	public void witherShorter(GameTestHelper helper) {
		Player player = wear(helper, TrimKind.RIB, 2);
		player.addEffect(new MobEffectInstance(MobEffects.WITHER, 200));
		int duration = player.getEffect(MobEffects.WITHER).getDuration();
		helper.assertTrue(duration == 92, "Khô héo phải còn 92 tick, đang là " + duration);
		helper.succeed();
	}

	@GameTest
	public void skeletonsPeaceful(GameTestHelper helper) {
		peaceful(helper, helper.spawn(EntityTypes.SKELETON, new BlockPos(1, 1, 1)), TrimKind.RIB, 4);
		peaceful(helper, helper.spawn(EntityTypes.WITHER_SKELETON, new BlockPos(1, 1, 1)), TrimKind.RIB, 4);
		peaceful(helper, helper.spawn(EntityTypes.PIGLIN, new BlockPos(1, 1, 1)), TrimKind.SNOUT, 4);
		peaceful(helper, helper.spawn(EntityTypes.HOGLIN, new BlockPos(1, 1, 1)), TrimKind.SNOUT, 4);
		peaceful(helper, helper.spawn(EntityTypes.PHANTOM, new BlockPos(1, 1, 1)), TrimKind.VEX, 2);
		peaceful(helper, helper.spawn(EntityTypes.VEX, new BlockPos(1, 1, 1)), TrimKind.VEX, 2);
		peaceful(helper, helper.spawn(EntityTypes.HUSK, new BlockPos(1, 1, 1)), TrimKind.DUNE, 2);
		helper.succeed();
	}

	private static void peaceful(GameTestHelper helper, Mob mob, TrimKind kind, int pieces) {
		Player player = wear(helper, kind, pieces);
		helper.assertTrue(!mob.canAttack(player), mob.getType() + " không được tấn công trước");
		mob.setLastHurtByMob(player);
		helper.assertTrue(mob.canAttack(player), mob.getType() + " bị đánh thì phải đánh lại được");
		mob.setLastHurtByMob(null);
		helper.assertTrue(mob.canAttack(wear(helper, kind, pieces - 1)), mob.getType() + " thiếu món thì vẫn bị tấn công");
		mob.discard();
	}

	@GameTest
	public void attributes(GameTestHelper helper) {
		Player shaper = wear(helper, TrimKind.SHAPER, 4);
		double reach = shaper.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE);
		TrimPerks.tick(shaper, helper.getLevel());
		helper.assertTrue(near(shaper.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE), reach + 2), "Thợ nặn phải với xa thêm 2 khối");
		shaper.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
		shaper.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
		shaper.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
		shaper.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
		TrimPerks.tick(shaper, helper.getLevel());
		helper.assertTrue(near(shaper.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE), reach), "Cởi giáp phải mất phần cộng");

		Player wayfinder = wear(helper, TrimKind.WAYFINDER, 2);
		TrimPerks.tick(wayfinder, helper.getLevel());
		helper.assertTrue(wayfinder.maxUpStep() >= 1.0F, "Người dò đường phải bước được bậc 1 khối");
		Player spire = wear(helper, TrimKind.SPIRE, 4);
		TrimPerks.tick(spire, helper.getLevel());
		helper.assertTrue(near(spire.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER), 0.84), "Xoắn ốc phải giảm 16% sát thương rơi");
		helper.succeed();
	}

	@GameTest
	public void sentryBlocksBehindOnce(GameTestHelper helper) {
		Player player = wear(helper, TrimKind.SENTRY, 4);
		player.setYHeadRot(0.0F);
		Mob zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 1));
		zombie.setNoAi(true);
		var source = helper.getLevel().damageSources().mobAttack(zombie);
		float health = player.getHealth();
		player.hurtServer(helper.getLevel(), source, 4.0F);
		helper.assertTrue(player.getHealth() == health, "Đòn đầu từ sau lưng phải bị chặn");
		player.hurtServer(helper.getLevel(), source, 4.0F);
		helper.assertTrue(player.getHealth() < health, "Đang hồi thì không chặn nữa");
		helper.succeed();
	}

	@GameTest
	public void vexPhases(GameTestHelper helper) {
		Player player = wear(helper, TrimKind.VEX, 4);
		Mob zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 4));
		zombie.setNoAi(true);
		var source = helper.getLevel().damageSources().mobAttack(zombie);
		float health = player.getHealth();
		for (int i = 0; i < 20 && player.getHealth() == health; i++) {
			player.hurtServer(helper.getLevel(), source, 4.0F);
		}
		float after = player.getHealth();
		helper.assertTrue(after < health, "Đòn đầu phải trúng");
		player.damageCooldownTime = 0;
		player.hurtServer(helper.getLevel(), source, 4.0F);
		helper.assertTrue(player.getHealth() == after, "Đang mờ thì đòn phải xuyên qua");
		helper.succeed();
	}

	@GameTest
	public void silenceAmbush(GameTestHelper helper) {
		Player player = wear(helper, TrimKind.SILENCE, 4);
		Mob zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 4));
		var source = helper.getLevel().damageSources().playerAttack(player);
		zombie.setTarget(null);
		helper.assertTrue(near(TrimPerks.modifyDamage(zombie, source, 10.0F), 15.0), "Đánh lén phải +50%");
		zombie.setLastHurtByMob(player);
		helper.assertTrue(near(TrimPerks.modifyDamage(zombie, source, 10.0F), 10.0), "Quái đã để ý thì sát thương thường");
		helper.assertTrue(near(player.getVisibilityPercent(helper.getLevel(), zombie), 0.42), "Khoảng cách phát hiện phải còn 42%");
		helper.succeed();
	}

	@GameTest
	public void wardShield(GameTestHelper helper) {
		Player player = wear(helper, TrimKind.WARD, 4);
		Mob zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 4));
		player.setHealth(4.0F);
		TrimPerks.tick(player, helper.getLevel());
		helper.assertTrue(player.getAbsorptionAmount() == 8.0F, "Phải có 4 tim Hấp thụ, đang là " + player.getAbsorptionAmount());
		helper.assertTrue(TrimPerks.isStunned(zombie), "Quái gần phải sững lại");
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void stunStopsMob(GameTestHelper helper) {
		Mob zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 2));
		TrimPerks.stun(zombie, 30);
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(TrimPerks.isStunned(zombie), "Phải còn tê liệt");
			helper.runAfterDelay(30, () -> {
				helper.assertTrue(!TrimPerks.isStunned(zombie), "Phải hết tê liệt");
				helper.succeed();
			});
		});
	}

	@GameTest
	public void boltChargedHit(GameTestHelper helper) {
		Player player = wear(helper, TrimKind.BOLT, 4);
		player.setSprinting(true);
		for (int i = 0; i < TrimlightConfig.get().abilities.boltChargeTicks; i++) {
			TrimPerks.tick(player, helper.getLevel());
		}
		Mob zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 4));
		zombie.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1.0F);
		helper.assertTrue(TrimPerks.isStunned(zombie), "Đòn tích điện phải làm tê liệt");
		helper.assertTrue(TrimState.of(player).chargedUntil == 0, "Đánh xong phải hết điện");
		helper.succeed();
	}

	@GameTest
	public void cobwebAndLightning(GameTestHelper helper) {
		Player wild = wear(helper, TrimKind.WILD, 4);
		helper.assertTrue(TrimPerks.ignoresStuck(wild, Blocks.COBWEB.defaultBlockState()), "Mạng nhện không được cản");
		helper.assertTrue(!TrimPerks.ignoresStuck(wild, Blocks.POWDER_SNOW.defaultBlockState()), "Bột tuyết vẫn cản");
		Player bolt = wear(helper, TrimKind.BOLT, 2);
		float health = bolt.getHealth();
		bolt.hurtServer(helper.getLevel(), helper.getLevel().damageSources().lightningBolt(), 5.0F);
		helper.assertTrue(bolt.getHealth() == health, "Phải miễn sát thương sét");
		helper.succeed();
	}

	@GameTest
	public void babiesGrowFaster(GameTestHelper helper) {
		Player player = wear(helper, TrimKind.RAISER, 2);
		Cow cow = helper.spawn(EntityTypes.COW, new BlockPos(2, 1, 3));
		cow.setAge(-1000);
		TrimPerks.growBabies(player, helper.getLevel());
		helper.assertTrue(cow.getAge() == -980, "Thú non phải lớn thêm 20 tick, đang là " + cow.getAge());
		helper.succeed();
	}

	@GameTest
	public void hostSharesMeal(GameTestHelper helper) {
		Player host = wear(helper, TrimKind.HOST, 4);
		var wolf = helper.spawn(EntityTypes.WOLF, new BlockPos(2, 1, 3));
		wolf.tame(host);
		wolf.setHealth(5.0F);
		TrimPerks.shareMeal(host, new ItemStack(Items.COOKED_BEEF));
		helper.assertTrue(wolf.getHealth() == 9.0F, "Sói phải hồi 4 máu, đang là " + wolf.getHealth());
		TrimPerks.shareMeal(host, new ItemStack(Items.ROTTEN_FLESH));
		helper.assertTrue(!wolf.hasEffect(MobEffects.HUNGER), "Không được chia hiệu ứng xấu");
		helper.succeed();
	}

	@GameTest
	public void barterDoubles(GameTestHelper helper) {
		Mob piglin = helper.spawn(EntityTypes.PIGLIN, new BlockPos(1, 1, 1));
		List<ItemStack> items = List.of(new ItemStack(Items.STRING, 3));
		helper.assertTrue(TrimPerks.modifyBarter(piglin, items).size() == 1, "Không có người chơi thì giữ nguyên");
		helper.succeed();
	}

	@GameTest
	public void duneBuries(GameTestHelper helper) {
		helper.setBlock(new BlockPos(2, 1, 2), Blocks.SAND);
		Player player = wear(helper, TrimKind.DUNE, 4);
		Vec3 pos = helper.absoluteVec(new Vec3(2.5, 2.0, 2.5));
		player.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		player.setOnGround(true);
		player.setShiftKeyDown(true);
		LivingEntity zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 5));
		for (int i = 0; i < 12; i++) {
			TrimPerks.tick(player, helper.getLevel());
		}
		helper.assertTrue(TrimState.of(player).sinking && !TrimState.of(player).buried, "Phải đang chìm dần, chưa vùi hẳn");
		for (int i = 0; i < 28; i++) {
			TrimPerks.tick(player, helper.getLevel());
		}
		helper.assertTrue(TrimState.of(player).buried, "Phải đang vùi mình");
		helper.assertTrue(player.getVisibilityPercent(helper.getLevel(), zombie) == 0.0, "Quái không được thấy từ xa");
		player.setShiftKeyDown(false);
		TrimPerks.tick(player, helper.getLevel());
		helper.assertTrue(!TrimState.of(player).buried && !TrimState.of(player).sinking, "Đứng dậy phải hết vùi");
		helper.succeed();
	}
}
