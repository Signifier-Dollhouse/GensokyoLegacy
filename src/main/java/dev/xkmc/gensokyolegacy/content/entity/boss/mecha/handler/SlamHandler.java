package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaConst;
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
	public int actTimeout() {
		return MechaConst.SLAM_TIMEOUT;
	}

	@Override
	public boolean actDone(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.elapsed() < fsm.charge()) return false;
		LivingEntity target = bot.getTarget();
		// the blast belongs to the landing, not to a mid-air pass over the player
		return target == null || bot.onGround() && bot.slamDiveRange(target);
	}

	@Override
	public void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.resetSlamDive();
	}

	@Override
	public void onActEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.slamImpact();
		bot.retreatAfterMelee(MechaConst.SLAM_RETREAT_TICKS);
	}

	@Override
	public int recover() {
		return MechaAnimTiming.ticksOr("fall_end", 16);
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.slamStep(target);
	}

}
