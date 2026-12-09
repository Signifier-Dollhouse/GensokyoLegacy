package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * One move's behaviour, held by the {@code Move} enum like a brew holds its {@code HexBrewHandler}.
 * Handlers carry no per-entity state: the FSM owns the timers and passes itself in so a handler can
 * fire once, advance a burst or read its phase. Charge depends on phase, so it gets the entity.
 * The defaults describe the idle/hover case.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public interface MechaMoveHandler {

	default int charge(MechaBotEntity bot) {
		return 0;
	}

	default int act() {
		return 0;
	}

	default int recover() {
		return 0;
	}

	default void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
	}

	default void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
	}

	default void onEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
	}

	default void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target) {
		bot.hoverToward(target == null ? null : target.position());
	}

}
