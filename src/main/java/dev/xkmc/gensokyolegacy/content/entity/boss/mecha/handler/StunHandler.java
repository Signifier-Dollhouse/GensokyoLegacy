package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** No attack: hover in place until the stun counter in the entity runs out. */
public class StunHandler implements MechaMoveHandler {

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.hoverStill();
	}

}
