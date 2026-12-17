package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.handler;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * One move's behaviour, held by the {@code Move} enum like a brew holds its {@code HexBrewHandler}.
 * Handlers carry no per-entity state: the FSM owns the timers and passes itself in so a handler can
 * fire once, advance a burst or read its phase. Charge depends on phase, so it gets the entity.
 * Fixed-length moves use the clip-derived {@link #act()}; a move with {@link #actTimeout()} runs until
 * {@link #actDone} or that cap, then the FSM calls {@link #onActEnd}. Every move declares its own
 * {@link #motion}; the remaining defaults describe a move with no charge, act or hooks.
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

	/** Hard cap in ticks for the active part; -1 keeps the clip-derived length. */
	default int actTimeout() {
		return -1;
	}

	/** A variable-length move ends its active part when this turns true. */
	default boolean actDone(MechaBotStateMachine fsm, MechaBotEntity bot) {
		return false;
	}

	default void onActEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
	}

	default void onStart(MechaBotStateMachine fsm, MechaBotEntity bot) {
	}

	default void onTick(MechaBotStateMachine fsm, MechaBotEntity bot) {
	}

	default void onEnd(MechaBotStateMachine fsm, MechaBotEntity bot) {
	}

	void motion(MechaBotStateMachine fsm, MechaBotEntity bot, @Nullable LivingEntity target);

}
