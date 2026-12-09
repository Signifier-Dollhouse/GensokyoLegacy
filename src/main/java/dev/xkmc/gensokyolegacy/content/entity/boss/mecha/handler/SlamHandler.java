package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Fly over the target on the flight loop, then drop for a radius-4 blast. */
public class SlamHandler implements MechaMoveHandler {

	@Override
	public int charge(MechaBotEntity bot) {
		int base = MechaAnimTiming.ticksOr("fly_start", 8);
		return bot.phase() == 1 ? base : base + MechaAnimTiming.ticksOr("fly_front", 15);
	}

	@Override
	public int act() {
		return Math.max(1, MechaAnimTiming.ticks("fly_front"));
	}

	@Override
	public int recover() {
		return MechaAnimTiming.ticksOr("fall_end", 16);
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
