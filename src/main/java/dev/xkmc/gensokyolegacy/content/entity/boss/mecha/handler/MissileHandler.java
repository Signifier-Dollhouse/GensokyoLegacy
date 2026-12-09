package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotAnim;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;

/** A single missile form: count, fan, speed, cloud, arm offset and its own animation. */
public class MissileHandler implements MechaMoveHandler {

	private final int count;
	private final float spread;
	private final float speed;
	private final boolean cloud;
	private final int side;
	private final MechaBotAnim anim;

	public MissileHandler(int count, float spread, float speed, boolean cloud, int side, MechaBotAnim anim) {
		this.count = count;
		this.spread = spread;
		this.speed = speed;
		this.cloud = cloud;
		this.side = side;
		this.anim = anim;
	}

	@Override
	public int charge() {
		return 30;
	}

	@Override
	public int act() {
		return 10;
	}

	@Override
	public int recover() {
		return 20;
	}

	@Override
	public void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
		if (fsm.fired() || fsm.elapsed() < fsm.charge()) return;
		fsm.setFired(true);
		bot.fireFan(count, spread, speed, cloud, side);
		bot.broadcastAnim(anim);
	}

}
