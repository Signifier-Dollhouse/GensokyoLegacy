package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaAnimTiming;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaBotAnim;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Single throws play start, throw, return; the phase 3 group uses the one-clip chest blast. */
public class LandmineHandler implements MechaMoveHandler {

	private final boolean group;

	public LandmineHandler() {
		this(false);
	}

	public LandmineHandler(boolean group) {
		this.group = group;
	}

	@Override
	public int charge(MechaBotEntity bot) {
		return group ? 0 : MechaAnimTiming.mineCharge(bot.phase() == 1);
	}

	@Override
	public int act() {
		return Math.max(1, MechaAnimTiming.ticks(group ? "attack_landmine" : "attack_throwing"));
	}

	@Override
	public int recover() {
		return group ? 0 : MechaAnimTiming.ticksOr("attack_throwing_end", 11);
	}

	@Override
	public void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (group) {
			bot.broadcastAnim(MechaBotAnim.LANDMINE_GROUP);
			return;
		}
		bot.broadcastAnim(bot.phase() == 1 ? MechaBotAnim.LANDMINE_START_FAST : MechaBotAnim.LANDMINE_START);
	}

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.moveIdle(target);
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		MechaBotAnim anim = group ? MechaBotAnim.LANDMINE_GROUP : MechaBotAnim.LANDMINE;
		int clipTick = fsm.elapsed() - fsm.charge();
		if (!group && clipTick == 0) bot.broadcastAnim(anim);
		if (fsm.fired() || clipTick != MechaAnimTiming.releaseTick(anim)) return;
		fsm.setFired(true);
		if (group) bot.throwLandmineGroup();
		else bot.throwLandmine();
	}

	@Override
	public void onActEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (!group) bot.broadcastAnim(MechaBotAnim.LANDMINE_END);
	}

}
