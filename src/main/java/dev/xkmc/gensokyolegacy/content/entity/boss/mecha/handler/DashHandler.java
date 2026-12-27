package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotAnim;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A forcefield charge on the flight loop, hitting again on each new contact. */
public class DashHandler implements MechaMoveHandler {

	private static final int TIMEOUT = 40, RETREAT_TICKS = 20;

	@Override
	public int charge(MechaBotEntity bot) {
		return MechaAnimTiming.ticksOr("fly_start", 8);
	}

	@Override
	public int actTimeout() {
		return TIMEOUT;
	}

	@Override
	public boolean actDone(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.elapsed() < fsm.charge()) return false;
		LivingEntity target = bot.getTarget();
		if (target == null) return true;
		Vec3 to = target.getEyePosition().subtract(bot.getEyePosition());
		return to.length() <= 1.5;
	}

	@Override
	public void onActEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
		// a very short dash still has to land its one hit, then back off
		bot.dashHit();
		bot.retreatAfterMelee(RETREAT_TICKS);
	}

	@Override
	public int recover() {
		return MechaAnimTiming.ticksOr("attack_knockback_end", 7);
	}

	@Override
	public void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.broadcastHeld(MechaBotAnim.DASH_START);
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.dashStep(target);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.stage() == MechaBotStateMachine.Stage.ACT) bot.dashHit();
	}

}
