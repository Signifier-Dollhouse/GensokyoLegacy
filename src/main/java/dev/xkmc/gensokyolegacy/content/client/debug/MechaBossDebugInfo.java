package dev.xkmc.gensokyolegacy.content.client.debug;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine.Move;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine.Stage;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaBotRig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The mecha's FSM and rig state for the debug glasses overlay. */
public class MechaBossDebugInfo {

	public static void tooltip(List<Component> lines, MechaBotEntity bot) {
		lines.add(Component.literal("Mecha Bot (phase " + (bot.syncedPhase() + 1) + ")")
				.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		Move[] moves = Move.values();
		Stage[] stages = Stage.values();
		lines.add(line("move", moves[Math.min(bot.getEntityData().get(MechaBotEntity.DATA_MOVE),
				moves.length - 1)].name()));
		lines.add(line("stage", stages[Math.min(bot.getEntityData().get(MechaBotEntity.DATA_STAGE),
				stages.length - 1)].name()));
		int timer = bot.getEntityData().get(MechaBotEntity.DATA_TIMER);
		int duration = bot.getEntityData().get(MechaBotEntity.DATA_DURATION);
		lines.add(line("elapsed", (duration - timer) + " / " + duration + " (timer " + timer + ")"));
		lines.add(line("cooldown", bot.getEntityData().get(MechaBotEntity.DATA_COOLDOWN)));
		lines.add(line("retreat", bot.getEntityData().get(MechaBotEntity.DATA_RETREAT)));
		lines.add(line("actEnded", bot.getEntityData().get(MechaBotEntity.DATA_ACT_ENDED)));
		lines.add(line("anim main", animation(bot, MechaBotRig.MAIN_CONTROLLER)));
		lines.add(line("anim one-shot", animation(bot, MechaBotRig.ONE_SHOT_CONTROLLER)));
	}

	private static String animation(MechaBotEntity bot, String controller) {
		var manager = bot.getAnimatableInstanceCache().getManagerForId(bot.getId());
		if (manager == null) return "none";
		var state = manager.getAnimationControllers().get(controller);
		var current = state == null ? null : state.getCurrentAnimation();
		return current == null || current.animation() == null ? "none" : current.animation().name();
	}

	private static Component line(String key, Object value) {
		return Component.literal(key + ": ").withStyle(ChatFormatting.GRAY)
				.append(Component.literal(String.valueOf(value)).withStyle(ChatFormatting.WHITE));
	}

}
