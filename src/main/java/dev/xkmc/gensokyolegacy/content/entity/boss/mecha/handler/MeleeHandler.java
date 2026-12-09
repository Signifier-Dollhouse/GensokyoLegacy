package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotAnim;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity.Loop;

/** The knockback sweep: start, looped wind-up in phase 1, attack, then return to the idle pose. */
public class MeleeHandler implements MechaMoveHandler {

	private static final String START = "attack_knockback_start";
	private static final String STARTING = "attack_knockback_starting";
	private static final String ATTACK = "attack_knockback";
	private static final String END = "attack_knockback_end";

	private static int startTicks() {
		return MechaAnimTiming.ticksOr(START, 10);
	}

	@Override
	public int charge(MechaBotEntity bot) {
		// the start clip is the minimum charge; phase 1 is long enough to loop the wind-up once
		return startTicks() + (bot.phase() == 0 ? MechaAnimTiming.ticksOr(STARTING, 15) : 0);
	}

	@Override
	public int act() {
		return Math.max(1, MechaAnimTiming.ticks(ATTACK));
	}

	@Override
	public int recover() {
		return MechaAnimTiming.ticksOr(END, 7);
	}

	@Override
	public void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.broadcastAnim(MechaBotAnim.MELEE_START);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		int e = fsm.elapsed(), charge = fsm.charge(), hit = charge + fsm.act();
		if (bot.phase() == 0 && e >= startTicks() && e < charge) {
			bot.setLoop(Loop.KNOCKBACK_STARTING);
		}
		if (e == charge) {
			bot.setLoop(Loop.HOVER);
			bot.broadcastAnim(MechaBotAnim.MELEE_ATTACK);
		}
		if (e >= hit) {
			if (!fsm.fired()) {
				fsm.setFired(true);
				bot.swing();
			}
			if (fsm.burst() == 0) {
				fsm.setBurst(1);
				bot.broadcastAnim(MechaBotAnim.MELEE_END);
			}
		}
	}

	@Override
	public void onEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.burst() == 0) bot.broadcastAnim(MechaBotAnim.MELEE_END);
	}

}
