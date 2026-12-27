package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler.*;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.world.entity.LivingEntity;

/**
 * Server-side move selector. Each {@link Move} owns a {@link MechaMoveHandler} that supplies its
 * timings, attack and motion; the FSM only runs the countdown, picks the next move and keeps the
 * few per-entity flags the handlers need. Persisted with the boss.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
@SerialClass
public class MechaBotStateMachine {

	public enum Move {
		IDLE(new IdleHandler()),
		// fire ticks come from the attack clips: Effect muzzle flares for arms/rockets,
		// Light_01/02 flashes for sustained fire; chest's 7-tick clip streams over 0..6
		MISSILE_RIGHT(new MissileHandler(MechaConst.P1_MISSILE_TICKS, MechaConst.P1_MISSILE_SPREAD,
				MechaConst.BULLET_SPEED, false, 1, MechaBotAnim.MISSILE_P1_RIGHT)),
		MISSILE_LEFT(new MissileHandler(MechaConst.P1_MISSILE_TICKS, MechaConst.P1_MISSILE_SPREAD,
				MechaConst.BULLET_SPEED, false, -1, MechaBotAnim.MISSILE_P1_LEFT)),
		MISSILE_ROCKET(new MissileHandler(MechaConst.ROCKET_FIRE_TICKS, MechaConst.ROCKET_SPREAD,
				MechaConst.MISSILE_SPEED, true, 0, MechaBotAnim.MISSILE_P2_ROCKET)),
		MISSILE_SUSTAIN(new SustainHandler()),
		MISSILE_CHEST(new MissileHandler(MechaConst.CHEST_FIRE_TICKS, MechaConst.CHEST_SPREAD,
				MechaConst.MISSILE_SPEED, true, 0, MechaBotAnim.MISSILE_P3)),
		LANDMINE(new LandmineHandler()),
		SWING(new MeleeHandler()),
		SLAM(new SlamHandler()),
		DASH(new DashHandler()),
		STUN(new StunHandler());

		public final MechaMoveHandler handler;

		Move(MechaMoveHandler handler) {
			this.handler = handler;
		}

		public boolean isMissile() {
			return name().startsWith("MISSILE_");
		}
	}

	public enum Stage {
		NONE, CHARGE, ACT, RECOVER
	}

	private final MechaBotEntity bot;

	@SerialField
	private int move = Move.IDLE.ordinal();
	@SerialField
	private int timer, duration;
	@SerialField
	private boolean fired;
	@SerialField
	private boolean actEnded;
	@SerialField
	private boolean pendingLandmine;
	@SerialField
	private int burst;
	@SerialField
	private int cooldown;

	MechaBotStateMachine(MechaBotEntity bot) {
		this.bot = bot;
	}

	public Move move() {
		var values = Move.values();
		return values[Math.min(move, values.length - 1)];
	}

	public int timer() {
		return timer;
	}

	public int duration() {
		return duration;
	}

	public int cooldown() {
		return cooldown;
	}

	public boolean actEnded() {
		return actEnded;
	}

	public boolean pendingLandmine() {
		return pendingLandmine;
	}

	/** Ticks since the current move started; handlers use this to place their hits. */
	public int elapsed() {
		return duration - timer;
	}

	public boolean fired() {
		return fired;
	}

	public void setFired(boolean value) {
		fired = value;
	}

	public int burst() {
		return burst;
	}

	public void setBurst(int value) {
		burst = value;
	}

	public int charge() {
		Move current = move();
		if (current == Move.STUN) return 0;
		return Math.max(0, duration - actOf(current) - current.handler.recover());
	}

	public int act() {
		return actOf(move());
	}

	public int recover() {
		return move().handler.recover();
	}

	public Stage stage() {
		if (move() == Move.IDLE) return Stage.NONE;
		int e = elapsed();
		if (e < charge()) return Stage.CHARGE;
		if (e < charge() + act()) return Stage.ACT;
		return Stage.RECOVER;
	}

	public void tick() {
		if (bot.level().isClientSide() || !bot.isAlive()) return;
		Move current = move();
		if (bot.isStunned()) {
			if (current != Move.STUN) {
				pendingLandmine = false;
				start(Move.STUN, bot.stunTicks());
			}
			if (timer > 0) timer--;
			Move.STUN.handler.onTick(this, bot);
			return;
		}
		if (current == Move.STUN) {
			finish();
			cooldown = MechaConst.STUN_COOLDOWN;
			return;
		}
		if (current != Move.IDLE) {
			if (timer > 0) timer--;
			current.handler.onTick(this, bot);
			if (stage() == Stage.ACT && current.handler.actDone(this, bot)) {
				timer = recover();
			}
			if (!actEnded && elapsed() >= charge() && timer <= recover()) {
				actEnded = true;
				current.handler.onActEnd(this, bot);
			}
			if (timer <= 0) {
				boolean wasMissile = current.isMissile();
				finish();
				if (wasMissile && pendingLandmine && bot.canThrowLandmine()) {
					pendingLandmine = false;
					start(Move.LANDMINE, total(Move.LANDMINE));
					return;
				}
				cooldown = bot.moveCooldown();
			}
			return;
		}
		if (bot.isRetreating()) return;
		if (cooldown > 0) cooldown--;
		// swing and dash bypass the cooldown; everything else waits for it
		chooseMove(cooldown <= 0);
	}

	private void chooseMove(boolean allowAll) {
		LivingEntity target = bot.getTarget();
		if (target == null || !target.isAlive() || bot.isRemoved()) return;
		double dist = bot.distanceTo(target);
		Move choice;
		if (dist <= MechaConst.MELEE_RANGE) {
			// phase 3 has no swing; phases 1-2 dash occasionally from inside swing range
			choice = bot.phase() > 0
					&& (bot.phase() == 2 || bot.getRandom().nextFloat() < MechaConst.DASH_IN_SWING_CHANCE)
					? Move.DASH : Move.SWING;
		} else if (dist <= MechaConst.DASH_SELECT_RANGE && bot.phase() > 0) {
			choice = Move.DASH;
		} else if (!allowAll) {
			// rolled every tick during cooldown, so the chance has to stay tiny
			if (dist > MechaConst.RANGED_SELECT_RANGE || bot.phase() == 0
					|| bot.getRandom().nextFloat() >= MechaConst.DASH_COOLDOWN_CHANCE) return;
			choice = Move.DASH;
		} else if (dist <= MechaConst.RANGED_SELECT_RANGE) {
			choice = bot.phase() > 0 && bot.getRandom().nextFloat() < MechaConst.DASH_MID_CHANCE
					? Move.DASH : randomMissile();
		} else {
			choice = bot.targetOnGround() && bot.getRandom().nextFloat() < MechaConst.SLAM_CHANCE
					? Move.SLAM : randomMissile();
		}
		if (choice.isMissile() && bot.canThrowLandmine()) {
			pendingLandmine = bot.phase() == 1 || bot.getRandom().nextFloat() < MechaConst.LANDMINE_P1_CHANCE;
		}
		start(choice, total(choice));
	}

	/** One missile form per phase; p1 alternates arms, p2 alternates rockets and sustained fire. */
	private Move randomMissile() {
		return switch (bot.phase()) {
			case 0 -> bot.getRandom().nextBoolean() ? Move.MISSILE_RIGHT : Move.MISSILE_LEFT;
			case 1 -> bot.getRandom().nextBoolean() ? Move.MISSILE_ROCKET : Move.MISSILE_SUSTAIN;
			default -> Move.MISSILE_CHEST;
		};
	}

	private void start(Move next, int length) {
		finish();
		move = next.ordinal();
		duration = Math.max(1, length);
		timer = duration;
		fired = false;
		actEnded = false;
		burst = 0;
		bot.clearHits();
		next.handler.onStart(this, bot);
		bot.syncMove();
	}

	private void finish() {
		Move prev = move();
		move = Move.IDLE.ordinal();
		timer = 0;
		duration = 0;
		fired = false;
		actEnded = false;
		burst = 0;
		if (prev != Move.IDLE) prev.handler.onEnd(this, bot);
		bot.clearHits();
		bot.syncMove();
	}

	private int total(Move m) {
		return chargeOf(m) + actOf(m) + m.handler.recover();
	}

	private int actOf(Move m) {
		int timeout = m.handler.actTimeout();
		return timeout >= 0 ? timeout : m.handler.act();
	}

	/** Each handler derives its charge from the clips it plays, including phase differences. */
	private int chargeOf(Move m) {
		return Math.max(0, m.handler.charge(bot));
	}

}
