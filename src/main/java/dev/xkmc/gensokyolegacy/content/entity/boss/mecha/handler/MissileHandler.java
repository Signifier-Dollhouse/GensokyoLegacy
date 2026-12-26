package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotAnim;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** A single missile form: fire ticks, fan, speed, cloud, homing, arm offset and its own animation. */
public class MissileHandler implements MechaMoveHandler {

	private final int[] fireTicks;
	private final float spread;
	private final float speed;
	private final boolean cloud;
	private final boolean homing;
	private final int side;
	private final MechaBotAnim anim;

	public MissileHandler(int[] fireTicks, float spread, float speed, boolean cloud, boolean homing,
						  int side, MechaBotAnim anim) {
		this.fireTicks = fireTicks;
		this.spread = spread;
		this.speed = speed;
		this.cloud = cloud;
		this.homing = homing;
		this.side = side;
		this.anim = anim;
	}

	@Override
	public int charge(MechaBotEntity bot) {
		int min = MechaAnimTiming.ticksOr("attack_knockback_start", 10);
		// phase 2 charges for the start clip only; the other phases hold the longer starting loop
		return bot.phase() == 1 ? min : min + MechaAnimTiming.ticksOr("attack_knockback_starting", 15);
	}

	@Override
	public int act() {
		return Math.max(1, MechaAnimTiming.ticks(anim.clip()));
	}

	@Override
	public int recover() {
		return MechaAnimTiming.ticksOr("attack_knockback_end", 7);
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.moveIdle(target);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		int local = fsm.elapsed() - fsm.charge();
		if (local < 0) return;
		if (local == 0) bot.broadcastAnim(anim);
		while (fsm.burst() < fireTicks.length && fireTicks[fsm.burst()] <= local) {
			int index = fsm.burst();
			fsm.setBurst(index + 1);
			bot.fireMissile(index, fireTicks.length, spread, speed, cloud, homing, side);
		}
		if (fsm.burst() >= fireTicks.length) fsm.setFired(true);
	}

}
