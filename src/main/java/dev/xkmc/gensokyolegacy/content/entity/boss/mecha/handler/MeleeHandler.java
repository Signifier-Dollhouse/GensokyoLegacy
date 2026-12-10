package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotAnim;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity.Loop;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** The knockback sweep: start, looped wind-up in phase 1, attack, then return to the idle pose. */
public class MeleeHandler implements MechaMoveHandler {

	private static final int RETREAT_TICKS = 20;

	private static final String START = "attack_knockback_start";
	private static final String STARTING = "attack_knockback_starting";
	private static final String ATTACK = "attack_knockback";
	private static final String END = "attack_knockback_end";

	private static int startTicks() {
		return MechaAnimTiming.ticksOr(START, 10);
	}

	@Override
	public int charge(MechaBotEntity bot) {
		// the start clip is the minimum charge; phase 1 is long enough to loop the wind-up once
		return startTicks() + (bot.phase() == 0 ? MechaAnimTiming.ticksOr(STARTING, 15) : 0);
	}

	@Override
	public int act() {
		return Math.max(1, MechaAnimTiming.ticks(ATTACK));
	}

	@Override
	public int recover() {
		return MechaAnimTiming.ticksOr(END, 7);
	}

	@Override
	public void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.broadcastAnim(MechaBotAnim.MELEE_START);
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.meleeStep(target);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		int e = fsm.elapsed(), charge = fsm.charge();
		if (bot.phase() == 0 && e >= startTicks() && e < charge) {
			bot.setLoop(Loop.KNOCKBACK_STARTING);
		}
		if (e == charge) {
			bot.setLoop(Loop.HOVER);
			bot.broadcastAnim(MechaBotAnim.MELEE_ATTACK);
		}
		// the swing waits for the bot to come down; a mid-air sweep would miss
		if (e >= charge && !fsm.fired()) {
			LivingEntity target = bot.getTarget();
			if (target == null || bot.meleeReady(target)) {
				fsm.setFired(true);
				fsm.setBurst(1);
				bot.swing();
				bot.retreatAfterMelee(RETREAT_TICKS);
				bot.broadcastAnim(MechaBotAnim.MELEE_END);
			}
		}
	}

	@Override
	public void onEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.burst() == 0) bot.broadcastAnim(MechaBotAnim.MELEE_END);
	}

}
