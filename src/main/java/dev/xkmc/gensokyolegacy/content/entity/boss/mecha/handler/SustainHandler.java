package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Phase 2 sustained fire: start clip, two cycles of the loop clip, then the end clip. */
public class SustainHandler implements MechaMoveHandler {

	private final int[] fireTicks;

	public SustainHandler(int[] fireTicks) {
		this.fireTicks = fireTicks;
	}

	@Override
	public int charge(MechaBotEntity bot) {
		return MechaAnimTiming.ticksOr("attack_sustainedfire_start", 20);
	}

	@Override
	public int act() {
		return MechaAnimTiming.ticksOr("attack_sustainedfire", 14) * 2;
	}

	@Override
	public int recover() {
		return MechaAnimTiming.ticksOr("attack_sustainedfire_end", 16);
	}

	@Override
	public void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.startSustain();
		fsm.setBurst(0);
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.moveIdle(target);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		int start = fsm.charge(), end = start + fsm.act();
		int e = fsm.elapsed();
		if (e >= start && e < end) {
			int local = e - start;
			while (fsm.burst() >= 0 && fsm.burst() < fireTicks.length
					&& fireTicks[fsm.burst()] <= local) {
				fsm.setBurst(fsm.burst() + 1);
				bot.fireSustainShot();
			}
		} else if (e >= end && fsm.burst() >= 0) {
			bot.endSustain();
			fsm.setBurst(-1);
		}
	}

	@Override
	public void onEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.burst() >= 0) bot.endSustain();
	}

}
