package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

/**
 * Mecha one-shots sent as entity events, with a fixed number of cycles for sustained fire.
 * The offset clears the youkai (71-120) and doll (66-70) ranges, so the same event id can never
 * be claimed by two rigs on one entity. Held clips need {@link #STOP_EVENT} after their duration
 * from {@link MechaAnimTiming}.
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
	HEADBUTT_START("attack_headbutt_start"),
	HEADBUTT_ATTACK("attack_headbutt"),
	HEADBUTT_END("attack_headbutt_end"),
	DASH_START("fly_start", true),
	TAKEOFF("fly_start", true),
	STUN_START("wrong_start", "wrong"),
	STUN_END("wrong_end", true),
	DEATH("fall_end", true),
	LANDMINE_START_FAST("attack_throwing_start");

	public static final byte EVENT_BASE = 100;
	public static final byte STOP_EVENT = 122;

	private final String[] clips;
	private final boolean held;

	MechaBotAnim(String clip) {
		this(clip, false);
	}

	MechaBotAnim(String clip, boolean held) {
		this.clips = new String[]{clip};
		this.held = held;
	}

	/** Play the start clip once, then loop the second clip until another event replaces it. */
	MechaBotAnim(String start, String loop) {
		this.clips = new String[]{start, loop};
		this.held = false;
	}

	public String[] clips() {
		return clips;
	}

	public String clip() {
		return clips[0];
	}

	public int transitionTicks() {
		return switch (this) {
			case MISSILE_P1_RIGHT, MISSILE_P1_LEFT, MISSILE_P2_ROCKET, MISSILE_P2_SUSTAIN_START,
					MISSILE_P2_SUSTAIN_END, MISSILE_P3, LANDMINE_START, LANDMINE_START_FAST, LANDMINE,
					LANDMINE_END, LANDMINE_GROUP -> 0;
			default -> 5;
		};
	}

	public double speed() {
		if (this != LANDMINE_START_FAST) return 1;
		return (double) MechaAnimTiming.mineCharge(false) / MechaAnimTiming.mineCharge(true);
	}

	/** Ticks after which a held pose must be released, or 0 for finite clips and pairs. */
	public int heldTicks() {
		return held ? MechaAnimTiming.ticks(clip()) : 0;
	}

	public byte event() {
		return (byte) (EVENT_BASE + ordinal());
	}

	public static MechaBotAnim byEvent(byte id) {
		int ord = id - EVENT_BASE;
		var values = values();
		return ord >= 0 && ord < values.length ? values[ord] : null;
	}

}
