package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaConst;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** No attack: free-fall to the ground until the stun counter in the entity runs out. */
public class StunHandler implements MechaMoveHandler {

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.setNoGravity(false);
		bot.setDeltaMovement(0, bot.getDeltaMovement().y, 0);
	}

	@Override
	public void onEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
		bot.retreatAfterMelee(MechaConst.STUN_RETREAT_TICKS);
	}

}
