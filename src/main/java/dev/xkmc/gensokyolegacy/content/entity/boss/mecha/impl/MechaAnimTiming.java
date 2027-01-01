package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

import java.util.Map;

import static java.util.Map.entry;

/**
 * Server mirror of {@code assets/gensokyolegacy/animations/mecha.animation.json} durations and release frames.
 * Round {@code animation_length} up for move budgets and release times to the nearest tick.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public final class MechaAnimTiming {

	public static final int SUSTAIN_CYCLES = 2;
	private static final double SUSTAIN_START = 1.0417, SUSTAIN_LOOP = 0.6667;
	private static final double[] SUSTAIN_FLASHES = {0, 0.1667, 0.375, 0.5417};
	public static final int SUSTAIN_OUTRO_TICK =
			(int) Math.floor((SUSTAIN_START + SUSTAIN_CYCLES * SUSTAIN_LOOP) * 20);

	private static final Map<String, Integer> TICKS = Map.ofEntries(
			entry("idle", 50),
			entry("walk", 14),
			entry("fly_start", 8),
			entry("fly_front", 15),
			entry("fly_left", 15),
			entry("fly_right", 15),
			entry("fly_back", 15),
			entry("fall_start", 17),
			entry("fall_end", 23),
			entry("wrong_start", 10),
			entry("wrong_end", 9),
			entry("attack_knockback_start", 10),
			entry("attack_knockback_starting", 15),
			entry("attack_knockback", 8),
			entry("attack_knockback_end", 7),
			entry("attack_rocket", 24),
			entry("attack_onlyrightarm", 20),
			entry("attack_onlyleftarm", 20),
			entry("attack_sustainedfire_start", (int) Math.ceil(SUSTAIN_START * 20)),
			entry("attack_sustainedfire", (int) Math.ceil(SUSTAIN_LOOP * 20)),
			entry("attack_sustainedfire_end", 17),
			entry("attack_throwing_start", 15),
			entry("attack_throwing", 11),
			entry("attack_throwing_end", 11),
			entry("attack_chest", 7),
			entry("attack_headbutt_start", 15),
			entry("attack_headbutt", 7),
			entry("attack_headbutt_end", 20),
			entry("attack_landmine", 9)
	);

	private MechaAnimTiming() {
	}

	public static int releaseTick(MechaBotAnim anim) {
		return switch (anim) {
			case MISSILE_P1_RIGHT, MISSILE_P1_LEFT, MISSILE_P2_ROCKET -> 14;
			case MISSILE_P3 -> 2;
			case LANDMINE -> 4;
			case LANDMINE_GROUP -> 6;
			default -> throw new IllegalArgumentException("No release frame for " + anim);
		};
	}

	public static int sustainShotAt(int elapsed) {
		for (int cycle = 0; cycle < SUSTAIN_CYCLES; cycle++) {
			double start = SUSTAIN_START + cycle * SUSTAIN_LOOP;
			for (int i = 0; i < SUSTAIN_FLASHES.length; i++) {
				if (elapsed == Math.round((start + SUSTAIN_FLASHES[i]) * 20))
					return cycle * SUSTAIN_FLASHES.length + i;
			}
		}
		return -1;
	}

	public static int mineCharge(boolean fast) {
		int ticks = ticksOr("attack_throwing_start", 15);
		return fast ? ticks / 2 : ticks;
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
