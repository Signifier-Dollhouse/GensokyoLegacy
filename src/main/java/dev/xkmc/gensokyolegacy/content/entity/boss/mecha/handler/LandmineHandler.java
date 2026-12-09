package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;

/** Throws a single mine; the boss's move cap is checked before the follow-up move is chosen. */
public class LandmineHandler implements MechaMoveHandler {

	@Override
	public int charge() {
		return 10;
	}

	@Override
	public int act() {
		return 6;
	}

	@Override
	public int recover() {
		return 15;
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.fired() || fsm.elapsed() < fsm.charge()) return;
		fsm.setFired(true);
		bot.throwLandmine();
	}

}
