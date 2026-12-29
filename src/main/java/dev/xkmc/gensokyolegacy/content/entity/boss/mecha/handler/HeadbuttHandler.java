package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaConst;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaBotAnim;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaBotMovement.Loop;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Phase 3 melee: wind up, charge forward, then shake off the daze. */
public class HeadbuttHandler implements MechaMoveHandler {

	private static final String START = "attack_headbutt_start";
	private static final String ATTACK = "attack_headbutt";
	private static final String END = "attack_headbutt_end";

	@Override
	public int charge(MechaBotEntity bot) {
		return MechaAnimTiming.ticksOr(START, 15);
	}

	@Override
	public int act() {
		return Math.max(1, MechaAnimTiming.ticks(ATTACK));
	}

	@Override
	public int recover() {
		return MechaAnimTiming.ticksOr(END, 20);
	}

	@Override
	public void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.broadcastAnim(MechaBotAnim.HEADBUTT_START);
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.meleeStep(target);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		int e = fsm.elapsed(), charge = fsm.charge();
		if (e == charge) {
			bot.setLoop(Loop.HOVER);
			bot.broadcastAnim(MechaBotAnim.HEADBUTT_ATTACK);
		}
		if (e >= charge && !fsm.fired()) {
			LivingEntity target = bot.getTarget();
			if (target == null || bot.meleeReady(target)) {
				fsm.setFired(true);
				fsm.setBurst(1);
				bot.swing();
				bot.retreatAfterMelee(MechaConst.MELEE_RETREAT_TICKS);
				bot.broadcastAnim(MechaBotAnim.HEADBUTT_END);
			}
		}
	}

	@Override
	public void onEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.burst() == 0) bot.broadcastAnim(MechaBotAnim.HEADBUTT_END);
	}

}
