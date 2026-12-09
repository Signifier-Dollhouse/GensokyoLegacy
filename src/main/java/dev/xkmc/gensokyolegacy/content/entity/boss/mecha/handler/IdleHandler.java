package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Distance keeping: approach, retreat, strafe or close in for melee. */
public class IdleHandler implements MechaMoveHandler {

	@Override
	public void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.moveIdle(target);
	}

}
