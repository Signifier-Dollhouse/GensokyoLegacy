package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotAnim;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** A single missile form: count, fan, speed, cloud, homing, arm offset and its own animation. */
public class MissileHandler implements MechaMoveHandler {

	private final int count;
	private final float spread;
	private final float speed;
	private final boolean cloud;
	private final boolean homing;
	private final int side;
	private final MechaBotAnim anim;

	public MissileHandler(int count, float spread, float speed, boolean cloud, boolean homing,
						  int side, MechaBotAnim anim) {
		this.count = count;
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
		int act = fsm.act();
		int local = fsm.elapsed() - fsm.charge();
		if (local < 0 || local >= act) return;
		if (local == 0) bot.broadcastAnim(anim);
		int due = Math.min(count, local * count / act + 1);
		while (fsm.burst() < due) {
			int index = fsm.burst();
			fsm.setBurst(index + 1);
			bot.fireMissile(index, count, spread, speed, cloud, homing, side);
		}
		if (fsm.burst() >= count) fsm.setFired(true);
	}

}
