package com.tranquoc.trimlight;

import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import org.jspecify.annotations.Nullable;

/** 18 mẫu trang trí giáp của game. */
public enum TrimKind {
	SENTRY(TrimPatterns.SENTRY),
	DUNE(TrimPatterns.DUNE),
	COAST(TrimPatterns.COAST),
	WILD(TrimPatterns.WILD),
	TIDE(TrimPatterns.TIDE),
	SNOUT(TrimPatterns.SNOUT),
	RIB(TrimPatterns.RIB),
	WARD(TrimPatterns.WARD),
	SILENCE(TrimPatterns.SILENCE),
	EYE(TrimPatterns.EYE),
	SPIRE(TrimPatterns.SPIRE),
	VEX(TrimPatterns.VEX),
	WAYFINDER(TrimPatterns.WAYFINDER),
	SHAPER(TrimPatterns.SHAPER),
	RAISER(TrimPatterns.RAISER),
	HOST(TrimPatterns.HOST),
	FLOW(TrimPatterns.FLOW),
	BOLT(TrimPatterns.BOLT);

	public static final TrimKind[] ALL = values();

	private final ResourceKey<TrimPattern> key;
	private final String id;

	TrimKind(ResourceKey<TrimPattern> key) {
		this.key = key;
		this.id = name().toLowerCase(Locale.ROOT);
	}

	public String id() {
		return id;
	}

	public ResourceKey<TrimPattern> key() {
		return key;
	}

	public static @Nullable TrimKind of(Holder<TrimPattern> pattern) {
		for (TrimKind kind : ALL) {
			if (pattern.is(kind.key)) {
				return kind;
			}
		}
		return null;
	}
}
