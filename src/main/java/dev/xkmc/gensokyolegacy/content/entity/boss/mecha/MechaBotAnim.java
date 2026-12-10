package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

/**
 * One-shots of the mecha rig, sent as entity events. The offset clears the youkai (71-120) and
 * doll (66-70) ranges, so the same event id can never be claimed by two rigs on one entity.
 * Held clips need {@link #STOP_EVENT} to hand their bones back, released after the clip's own
 * duration from {@link MechaAnimTiming}.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public enum MechaBotAnim {

	MISSILE_P1_RIGHT("attack_onlyrightarm", false),
	MISSILE_P1_LEFT("attack_onlyleftarm", false),
	MISSILE_P2_ROCKET("attack_rocket", false),
	MISSILE_P2_SUSTAIN_START("attack_sustainedfire_start", false),
	MISSILE_P2_SUSTAIN_END("attack_sustainedfire_end", false),
	MISSILE_P3("attack_chest", false),
	LANDMINE_START("attack_throwing_start", false),
	LANDMINE("attack_throwing", false),
	LANDMINE_END("attack_throwing_end", false),
	MELEE_START("attack_knockback_start", false),
	MELEE_ATTACK("attack_knockback", false),
	MELEE_END("attack_knockback_end", false),
	DASH_START("fly_start", true),
	TAKEOFF("fly_start", true),
	STUN_START("wrong_start", true),
	STUN_END("wrong_end", true),
	HURT("attack_knockback_end", false),
	DEATH("fall_end", true);

	public static final byte EVENT_BASE = 100;
	public static final byte STOP_EVENT = 121;

	private final String clip;
	private final boolean held;

	MechaBotAnim(String clip, boolean held) {
		this.clip = clip;
		this.held = held;
	}

	public String clip() {
		return clip;
	}

	/** Ticks after which a held pose must be released, or 0 for finite clips. */
	public int heldTicks() {
		return held ? MechaAnimTiming.ticks(clip) : 0;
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
