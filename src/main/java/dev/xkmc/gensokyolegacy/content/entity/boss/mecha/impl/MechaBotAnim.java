package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

import org.jetbrains.annotations.Nullable;

/**
 * Mecha one-shots and their release events, timed by {@link MechaAnimTiming}.
 * Each timed hold has a distinct {@link #stopEvent()} so a late release cannot cancel another action.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public enum MechaBotAnim {

	MISSILE_P1_RIGHT("attack_onlyleftarm"),
	MISSILE_P1_LEFT("attack_onlyrightarm"),
	MISSILE_P2_ROCKET("attack_rocket"),
	MISSILE_P2_SUSTAIN_START("attack_sustainedfire_start", "attack_sustainedfire"),
	MISSILE_P2_SUSTAIN_END("attack_sustainedfire_end"),
	MISSILE_P3("attack_chest"),
	LANDMINE_START("attack_throwing_start"),
	LANDMINE("attack_throwing"),
	LANDMINE_END("attack_throwing_end"),
	LANDMINE_GROUP("attack_landmine"),
	MELEE_START("attack_knockback_start", "attack_knockback_starting"),
	MELEE_ATTACK("attack_knockback"),
	MELEE_END("attack_knockback_end"),
	HEADBUTT_START("attack_headbutt_start", "attack_headbutt"),
	HEADBUTT_END("attack_headbutt_end"),
	DASH_START("fly_start", 122),
	TAKEOFF("fly_start", 121),
	STUN_START("wrong_start", "wrong"),
	STUN_END("wrong_end", 123),
	DEATH("fall_end"),
	LANDMINE_START_FAST("attack_throwing_start");

	public static final byte EVENT_BASE = 100;

	private final String[] clips;
	private final byte stopEvent;

	MechaBotAnim(String clip) {
		this(clip, 0);
	}

	MechaBotAnim(String clip, int stopEvent) {
		this.clips = new String[]{clip};
		this.stopEvent = (byte) stopEvent;
	}

	/** Play the start clip once, then loop the second clip until another event replaces it. */
	MechaBotAnim(String start, String loop) {
		this.clips = new String[]{start, loop};
		this.stopEvent = 0;
	}

	public String[] clips() {
		return clips;
	}

	public String clip() {
		return clips[0];
	}

	public byte stopEvent() {
		return stopEvent;
	}

	int blendFrom(@Nullable MechaBotAnim previous, @Nullable String previousClip) {
		if (previous == this) return 0;
		return switch (this) {
			case LANDMINE -> previous == LANDMINE_START || previous == LANDMINE_START_FAST ? 0 : 2;
			case LANDMINE_END -> previous == LANDMINE ? 0 : 2;
			case MELEE_END -> previous == MELEE_ATTACK ? 0 : 2;
			case HEADBUTT_END -> previous == HEADBUTT_START ? 0 : 2;
			case STUN_END -> STUN_START.clips[1].equals(previousClip) ? 0 : 2;
			case MELEE_ATTACK, STUN_START -> 1;
			default -> 2;
		};
	}

	public double speed() {
		if (this != LANDMINE_START_FAST) return 1;
		return (double) MechaAnimTiming.mineCharge(false) / MechaAnimTiming.mineCharge(true);
	}

	/** Ticks after which a held pose must be released, or 0 for finite clips and pairs. */
	public int heldTicks() {
		return stopEvent == 0 ? 0 : MechaAnimTiming.ticks(clip());
	}

	public byte event() {
		return (byte) (EVENT_BASE + ordinal());
	}

	public static @Nullable MechaBotAnim byEvent(byte id) {
		int ord = id - EVENT_BASE;
		var values = values();
		return ord >= 0 && ord < values.length ? values[ord] : null;
	}

	public static @Nullable MechaBotAnim byStopEvent(byte id) {
		if (id != 0) {
			for (var anim : values()) if (anim.stopEvent == id) return anim;
		}
		return null;
	}

}
