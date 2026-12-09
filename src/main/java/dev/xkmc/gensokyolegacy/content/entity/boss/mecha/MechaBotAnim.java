package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

/**
 * One-shots of the mecha rig, sent as entity events. The offset clears the youkai (71-120) and
 * doll (66-70) ranges, so the same event id can never be claimed by two rigs on one entity.
 * Held clips need {@link #STOP_EVENT} to hand their bones back to the loop controller.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public enum MechaBotAnim {

	SWING("attack_knockback", 0),
	MISSILE_P1_RIGHT("attack_onlyrightarm", 0),
	MISSILE_P1_LEFT("attack_onlyleftarm", 0),
	MISSILE_P2_ROCKET("attack_rocket", 0),
	MISSILE_P2_SUSTAIN_START("attack_sustainedfire_start", 0),
	MISSILE_P2_SUSTAIN_END("attack_sustainedfire_end", 0),
	MISSILE_P3("attack_chest", 0),
	LANDMINE("attack_throwing", 0),
	TAKEOFF("fly_start", 8),
	STUN_START("wrong_start", 7),
	STUN_END("wrong_end", 8),
	HURT("attack_knockback_end", 0),
	DEATH("fall_end", 0);

	public static final byte EVENT_BASE = 100;
	public static final byte STOP_EVENT = 121;

	private final String clip;
	private final int heldTicks;

	MechaBotAnim(String clip, int heldTicks) {
		this.clip = clip;
		this.heldTicks = heldTicks;
	}

	public String clip() {
		return clip;
	}

	/** Ticks after which a held pose must be released, or 0 for finite clips. */
	public int heldTicks() {
		return heldTicks;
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
