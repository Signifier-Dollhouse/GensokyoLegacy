package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;

/** Phase 2 sustained fire: opens the loop, streams bursts, then closes it. */
public class SustainHandler implements MechaMoveHandler {

	@Override
	public int charge() {
		return 30;
	}

	@Override
	public int act() {
		return 30;
	}

	@Override
	public int recover() {
		return 20;
	}

	@Override
	public void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.startSustain();
		fsm.setBurst(1);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		int start = fsm.charge(), end = start + fsm.act();
		int e = fsm.elapsed();
		if (e >= start && e < end) {
			if (fsm.burst() % 6 == 0) bot.fireSustainBurst(fsm.burst() / 6);
			fsm.setBurst(fsm.burst() + 1);
		} else if (e >= end && fsm.burst() >= 0) {
			bot.endSustain();
			fsm.setBurst(-1);
		}
	}

	@Override
	public void onEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.burst() >= 0) bot.endSustain();
	}

}
