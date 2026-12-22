package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotAnim;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** The throw animation in three beats: start, throw, return. */
public class LandmineHandler implements MechaMoveHandler {

	@Override
	public int charge(MechaBotEntity bot) {
		int base = MechaAnimTiming.ticksOr("attack_throwing_start", 15);
		return bot.phase() == 1 ? base / 2 : base;
	}

	@Override
	public int act() {
		return Math.max(1, MechaAnimTiming.ticks("attack_throwing"));
	}

	@Override
	public int recover() {
		return MechaAnimTiming.ticksOr("attack_throwing_end", 11);
	}

	@Override
	public void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.broadcastAnim(MechaBotAnim.LANDMINE_START);
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.moveIdle(target);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.fired() || fsm.elapsed() < fsm.charge()) return;
		fsm.setFired(true);
		bot.throwLandmine();
	}

	@Override
	public void onEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.broadcastAnim(MechaBotAnim.LANDMINE_END);
	}

}
