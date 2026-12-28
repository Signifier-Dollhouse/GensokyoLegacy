package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Phase 2 sustained fire: start clip, two cycles of the loop clip, then the end clip. */
public class SustainHandler implements MechaMoveHandler {

	@Override
	public int charge(MechaBotEntity bot) {
		return MechaAnimTiming.ticksOr("attack_sustainedfire_start", 20);
	}

	@Override
	public int act() {
		return MechaAnimTiming.ticks("attack_sustainedfire") * MechaAnimTiming.SUSTAIN_CYCLES;
	}

	@Override
	public int recover() {
		return MechaAnimTiming.ticksOr("attack_sustainedfire_end", 16);
	}

	@Override
	public void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.startSustain();
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.moveIdle(target);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.elapsed() == MechaAnimTiming.SUSTAIN_OUTRO_TICK) bot.endSustain();
		int shot = MechaAnimTiming.sustainShotAt(fsm.elapsed());
		if (shot >= 0) bot.fireSustainShot();
	}

}
