package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

/**
 * Tunable parameters of the mecha's attacks, kept in one place.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public final class MechaConst {

	private MechaConst() {
	}

	// --- Damage ---

	public static final float BULLET_DAMAGE = 6;
	public static final double ATTACK_DAMAGE = 10;
	public static final float DASH_DAMAGE_MULT = 1f;
	public static final float SLAM_DAMAGE_MULT = 1.5f;
	public static final double EXPLOSION_DAMAGE_SCALE = 7.0;
	public static final double EXPLOSION_DAMAGE_BASE = 1.0;
	public static final float FORCEFIELD_DAMAGE_MULT = 0.5f;

	// --- Bullets and missiles ---

	public static final float BULLET_SPEED = 1.2f;
	public static final int BULLET_LIFE = 100;
	public static final double BULLET_SIDE_OFFSET = 0.5;
	public static final float MISSILE_SPEED = 0.6f;
	public static final int MISSILE_LIFE = 100, MISSILE_SELF_HURT_DELAY = 40;
	public static final double MISSILE_HOMING_MIN_SPEED = 0.5;
	public static final float MISSILE_HOMING_TURN = 0.08f;
	public static final float MISSILE_RADIUS = 2;
	public static final int[] P1_MISSILE_TICKS = {14, 15, 16};
	public static final int P1_BULLET_COUNT = 3;
	public static final float P1_MISSILE_SPREAD = 10;
	public static final int[] ROCKET_FIRE_TICKS = {14, 15, 16, 17};
	public static final float ROCKET_SPREAD = 15;
	public static final int[] CHEST_FIRE_TICKS = {2, 3, 4, 5, 6, 7, 8};
	public static final int CHEST_BULLET_COUNT = 3;
	public static final float CHEST_SPREAD = 10;

	// --- Melee ---

	public static final double MELEE_RANGE = 4;
	public static final int MELEE_RETREAT_TICKS = 20;
	public static final double KNOCKBACK_STRENGTH = 3, KNOCKBACK_UP = 0.4;

	// --- Slam ---

	public static final double SLAM_SPEED = 2;
	public static final double SLAM_AIM_HEIGHT = 4;
	public static final double SLAM_DIVE_RANGE = 3;
	public static final double SLAM_DIVE_START = 1, SLAM_DIVE_ACCEL = 0.3, SLAM_DIVE_MAX = 4;
	public static final double SLAM_DIVE_HORIZONTAL = 0.25;
	public static final float SLAM_RADIUS = 4;
	public static final int SLAM_TIMEOUT = 40, SLAM_RETREAT_TICKS = 20;
	public static final double SLAM_FORCE_RANGE = 24;
	public static final int SLAM_MAX_FALL_TICKS = 20;
	public static final int[] SLAM_PAUSE_TICKS = {20, 14, 10};

	// --- Dash ---

	public static final double DASH_SPEED = 0.6;
	public static final double DASH_DONE_DIST = 1.5;
	public static final double DASH_HIT_RANGE = 3;
	public static final int DASH_TIMEOUT = 40, DASH_RETREAT_TICKS = 20;
	public static final float DASH_BREAK_RESISTANCE = 4f;

	// --- Landmine ---

	public static final int LANDMINE_PLAYER_ARM_TICKS = 3, LANDMINE_BOSS_ARM_TICKS = 10;
	public static final int LANDMINE_LIFE = 600;
	public static final double LANDMINE_MAX_OWNER_DIST = 32;
	public static final double LANDMINE_TRIGGER_INFLATE = 1;
	public static final float LANDMINE_RADIUS = 3;
	public static final float LANDMINE_BOSS_SPEED = 1.1f, LANDMINE_BOSS_UP = 0.25f;
	public static final double LANDMINE_BOSS_OFFSET = 1.5;
	public static final float LANDMINE_PLAYER_SPEED = 1f, LANDMINE_PLAYER_UP = 0f;
	public static final double LANDMINE_PLAYER_OFFSET = 0.7, LANDMINE_PLAYER_DROP = 0.3;
	public static final int LANDMINE_CAP_P1 = 5, LANDMINE_CAP_P2 = 20, LANDMINE_CAP_P3 = 20;
	public static final int LANDMINE_GROUP_MIN = 4, LANDMINE_GROUP_MAX = 8;
	public static final float LANDMINE_GROUP_YAW_STD = 10f, LANDMINE_GROUP_PITCH_STD = 5f;
	public static final double LANDMINE_GROUP_SPEED_STD = 0.15, LANDMINE_GROUP_GAUSS_CLAMP = 2;

	// --- Stun ---

	public static final int STUN_TICKS = 100;
	public static final int STUN_RETREAT_TICKS = 40;
	public static final float STUN_TRIGGER = 50;
	public static final float STUN_ARMOR_MULT = 0.2f;

	// --- Move selection and pacing ---

	public static final int COOLDOWN_P1 = 60, COOLDOWN_P2 = 40, COOLDOWN_P3 = 50;
	public static final int STUN_COOLDOWN = 20;
	public static final double DASH_SELECT_RANGE = 6, RANGED_SELECT_RANGE = 16;
	public static final float MELEE_DASH_CHANCE = 0.3f, DASH_COOLDOWN_CHANCE = 0.01f;
	public static final float DASH_MID_CHANCE = 0.25f, SLAM_CHANCE = 0.25f;
	public static final float[] SLAM_RANGED_CHANCE = {0.1f, 0.2f, 0.3f};
	public static final float LANDMINE_P1_CHANCE = 0.5f;

	// --- Explosion ---

	public static final double EXPLOSION_REACH_MULT = 2.0;

}
