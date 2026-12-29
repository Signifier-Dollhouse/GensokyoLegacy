package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaConst;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Fly over the target on the flight loop, pause, then drop onto the locked point. */
public class SlamHandler implements MechaMoveHandler {

	@Override
	public int charge(MechaBotEntity bot) {
		int base = MechaAnimTiming.ticksOr("fly_start", 8);
		return bot.phase() == 1 ? base : base + MechaAnimTiming.ticksOr("fly_front", 15);
	}

	@Override
	public int actTimeout() {
		// the chase timeout plus the longest pause and a safety margin for the dive
		return MechaConst.SLAM_TIMEOUT + MechaConst.SLAM_PAUSE_TICKS[0] + MechaConst.SLAM_MAX_FALL_TICKS;
	}

	@Override
	public boolean actDone(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.elapsed() < fsm.charge()) return false;
		LivingEntity target = bot.getTarget();
		if (target == null) return true;
		// once locked the dive must finish; the timeout only caps the chase
		if (bot.slamLocked()) return bot.onGround();
		return fsm.elapsed() - fsm.charge() >= MechaConst.SLAM_TIMEOUT;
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
		return MechaAnimTiming.ticksOr("fall_end", 23);
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.slamStep(target);
	}

}
