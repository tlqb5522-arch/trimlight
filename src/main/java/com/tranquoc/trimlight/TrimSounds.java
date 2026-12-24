package com.tranquoc.trimlight;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Âm thanh riêng để phụ đề ghi đúng khả năng; tiếng lấy từ game (assets/trimlight/sounds.json). */
public final class TrimSounds {
	public static final SoundEvent AIR_JUMP = register("air_jump");
	public static final SoundEvent SAND_SINK = register("sand_sink");
	public static final SoundEvent SENTRY_BLOCK = register("sentry_block");
	public static final SoundEvent WARD_SHIELD = register("ward_shield");
	public static final SoundEvent VEX_PHASE = register("vex_phase");
	public static final SoundEvent BOLT_CHARGED = register("bolt_charged");
	public static final SoundEvent BOLT_STRIKE = register("bolt_strike");

	private TrimSounds() {
	}

	private static SoundEvent register(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, Trimlight.id(name), SoundEvent.createVariableRangeEvent(Trimlight.id(name)));
	}

	static void init() {
	}
}
