package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

import java.util.Map;

import static java.util.Map.entry;

/**
 * Hardcoded mirror of the {@code animation_length} values in
 * {@code assets/gensokyolegacy/animations/mecha.animation.json}, converted from seconds to ticks and
 * rounded up. Move handlers use these so their charge/act/recover match the clips they play.
 * The sheet is not read at runtime; update this table when a clip's length changes.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public final class MechaAnimTiming {

	private static final Map<String, Integer> TICKS = Map.ofEntries(
			entry("idle", 50),
			entry("walk", 14),
			entry("fly_start", 8),
			entry("fly_front", 15),
			entry("fly_left", 15),
			entry("fly_right", 15),
			entry("fly_back", 15),
			entry("fall_start", 6),
			entry("fall_end", 16),
			entry("wrong_start", 8),
			entry("wrong_end", 9),
			entry("attack_knockback_start", 10),
			entry("attack_knockback_starting", 15),
			entry("attack_knockback", 8),
			entry("attack_knockback_end", 7),
			entry("attack_rocket", 24),
			entry("attack_onlyrightarm", 20),
			entry("attack_onlyleftarm", 20),
			entry("attack_sustainedfire_start", 21),
			entry("attack_sustainedfire", 14),
			entry("attack_sustainedfire_end", 17),
			entry("attack_throwing_start", 15),
			entry("attack_throwing", 11),
			entry("attack_throwing_end", 11),
			entry("attack_chest", 7)
	);

	private MechaAnimTiming() {
	}

	/** Clip length in ticks; 0 when the clip has no declared length. */
	public static int ticks(String clip) {
		return TICKS.getOrDefault(clip, 0);
	}

	/** Clip length with a floor, used when a clip is missing from the table. */
	public static int ticksOr(String clip, int fallback) {
		return Math.max(fallback, ticks(clip));
	}

}
