package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;

/** The arm sweep: a 4-block forward hit once the charge has run out. */
public class MeleeHandler implements MechaMoveHandler {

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
		return 20;
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.fired() || fsm.elapsed() < fsm.charge()) return;
		fsm.setFired(true);
		bot.swing();
	}

}
