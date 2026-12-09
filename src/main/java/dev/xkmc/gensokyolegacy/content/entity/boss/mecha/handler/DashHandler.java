package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** A forcefield charge on the flight loop, with one hit per target. */
public class DashHandler implements MechaMoveHandler {

	@Override
	public int charge() {
		return 15;
	}

	@Override
	public int act() {
		return 20;
	}

	@Override
	public int recover() {
		return 25;
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.dashStep(target);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.elapsed() >= fsm.charge() && fsm.elapsed() < fsm.charge() + fsm.act()) bot.dashHit();
	}

}
