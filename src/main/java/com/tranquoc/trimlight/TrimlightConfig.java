package com.tranquoc.trimlight;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/** Cấu hình ở config/trimlight.json. Phần trăm ghi dạng số thập phân (0.02 = 2%), thời gian tính bằng tick (20 = 1 giây). */
public final class TrimlightConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static TrimlightConfig instance = new TrimlightConfig();

	/** Bật / tắt khả năng của từng mẫu. */
	public Map<String, Boolean> patterns = new LinkedHashMap<>();
	public Glow glow = new Glow();
	public Hud hud = new Hud();
	public PerPiece perPiece = new PerPiece();
	public Abilities abilities = new Abilities();

	public static final class Glow {
		public boolean enabled = true;
		/** Độ sáng theo vật liệu, 0–1. Vật liệu không có tên ở đây dùng defaultStrength. */
		public Map<String, Float> strength = new LinkedHashMap<>();
		public float defaultStrength = 0.95F;
		/** Sáng theo nhịp khi mặc đủ 4 món cùng mẫu. */
		public boolean fullSetPulse = true;
		public float pulseDepth = 0.25F;
		public int pulseTicks = 60;
		/** Chiếu sáng 1 ô quanh người mặc; lightLevel là mức sáng (0–15) khi đủ 4 món vật liệu sáng nhất. */
		public boolean lightAround = true;
		public int lightLevel = 14;
	}

	public static final class Hud {
		public boolean sentryArrows = true;
		public boolean wayfinderCompass = true;
	}

	/** Chỉ số cộng theo từng món. */
	public static final class PerPiece {
		public float sentryProjectile = 0.02F;
		public float duneSandSpeed = 0.02F;
		public float coastSwim = 0.04F;
		public float wildPoisonThorns = 0.05F;
		public float tideWetDamage = 0.015F;
		public float snoutFire = 0.03F;
		public float ribWitherTime = 0.04F;
		public float wardKnockback = 0.02F;
		public float silenceDetection = 0.04F;
		public float eyeBlindTime = 0.06F;
		public float spireFall = 0.04F;
		public float vexDodge = 0.005F;
		public float wayfinderHunger = 0.02F;
		public float shaperMining = 0.015F;
		public float raiserCrops = 0.015F;
		public float hostGuard = 0.01F;
		public float flowSpeed = 0.01F;
		public float boltAttackSpeed = 0.01F;
	}

	/** Khả năng ở mốc 2 và 4 món. */
	public static final class Abilities {
		public int sentryRange = 24;
		public int sentryBlockCooldown = 400;
		public int duneBuryTicks = 30;
		public float coastBoat = 0.2F;
		public int coastChestRange = 32;
		public int tideHealInterval = 80;
		public float snoutDoubleBarter = 0.25F;
		public float wardHealth = 0.3F;
		public int wardAbsorptionHearts = 4;
		public int wardStunTicks = 40;
		public int wardCooldown = 1800;
		public float silenceDetection = 0.5F;
		public float silenceAmbush = 0.5F;
		public int eyeRange = 16;
		public int eyeStillTicks = 40;
		public int vexPhaseTicks = 30;
		public int vexCooldown = 240;
		public float wayfinderHunger = 0.3F;
		public float shaperReachTwo = 1.0F;
		public float shaperReachFour = 2.0F;
		public float shaperAnvil = 0.3F;
		public int raiserRange = 8;
		public float raiserTwins = 0.25F;
		public int hostRange = 8;
		public int hostHealInterval = 100;
		public float hostShare = 0.5F;
		public int boltChargeTicks = 100;
		public int boltStunTicks = 30;
	}

	private TrimlightConfig() {
		fillDefaults();
	}

	public static TrimlightConfig get() {
		return instance;
	}

	public boolean enabled(TrimKind kind) {
		return patterns.getOrDefault(kind.id(), true);
	}

	private void fillDefaults() {
		if (patterns == null) {
			patterns = new LinkedHashMap<>();
		}
		for (TrimKind kind : TrimKind.ALL) {
			patterns.putIfAbsent(kind.id(), true);
		}
		if (glow == null) {
			glow = new Glow();
		}
		if (glow.strength == null) {
			glow.strength = new LinkedHashMap<>();
		}
		Map<String, Float> strength = glow.strength;
		strength.putIfAbsent("copper", 0.45F);
		strength.putIfAbsent("iron", 0.65F);
		strength.putIfAbsent("quartz", 0.9F);
		strength.putIfAbsent("netherite", 0.95F);
		strength.putIfAbsent("gold", 0.95F);
		strength.putIfAbsent("diamond", 0.95F);
		strength.putIfAbsent("emerald", 0.95F);
		strength.putIfAbsent("resin", 0.95F);
		strength.putIfAbsent("lapis", 1.0F);
		strength.putIfAbsent("redstone", 1.0F);
		strength.putIfAbsent("amethyst", 1.0F);
		if (hud == null) {
			hud = new Hud();
		}
		if (perPiece == null) {
			perPiece = new PerPiece();
		}
		if (abilities == null) {
			abilities = new Abilities();
		}
		Abilities a = abilities;
		a.tideHealInterval = Math.max(1, a.tideHealInterval);
		a.hostHealInterval = Math.max(1, a.hostHealInterval);
		a.coastChestRange = Math.clamp(a.coastChestRange, 1, 64);
		glow.pulseTicks = Math.max(1, glow.pulseTicks);
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("trimlight.json");
		if (Files.exists(path)) {
			try {
				TrimlightConfig loaded = GSON.fromJson(Files.readString(path), TrimlightConfig.class);
				if (loaded != null) {
					loaded.fillDefaults();
					instance = loaded;
				}
			} catch (Exception e) {
				// File hỏng: dùng mặc định và không ghi đè, để người chơi còn sửa được.
				Trimlight.LOGGER.error("Không đọc được {}, dùng cấu hình mặc định", path, e);
				return;
			}
		}
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(instance));
		} catch (IOException e) {
			Trimlight.LOGGER.error("Không ghi được {}", path, e);
		}
	}
}
