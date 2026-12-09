package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Fly over the target on the flight loop, then drop for a radius-4 blast. */
public class SlamHandler implements MechaMoveHandler {

	@Override
	public int charge() {
		return 20;
	}

	@Override
	public int act() {
		return 24;
	}

	@Override
	public int recover() {
		return 26;
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.slamStep(target);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.fired() || fsm.elapsed() < fsm.charge() + fsm.act()) return;
		fsm.setFired(true);
		bot.slamImpact();
	}

}
