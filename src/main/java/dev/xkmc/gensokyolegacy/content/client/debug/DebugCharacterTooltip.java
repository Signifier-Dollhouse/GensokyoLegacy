package dev.xkmc.gensokyolegacy.content.client.debug;

import dev.xkmc.gensokyolegacy.content.block.base.IDebugInfoBlockEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.dolls.ghost.GhostPowerHolder;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.content.item.debug.GhostDebugInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

import java.util.List;

public class DebugCharacterTooltip {

	/**
	 * @return true if a bed or character overlay was added.
	 */
	public static boolean add(Player player, List<Component> lines, long gameTime) {
		var level = player.level();
		var hit = Minecraft.getInstance().hitResult;
		if (hit instanceof BlockHitResult block) {
			if (level.getBlockEntity(block.getBlockPos()) instanceof IDebugInfoBlockEntity bed) {
				BedInfoClientManager.tooltip(lines, gameTime, bed);
				return true;
			}
		} else if (hit instanceof EntityHitResult ehit) {
			if (ehit.getEntity() instanceof MechaBotEntity bot) {
				MechaBossDebugInfo.tooltip(lines, bot);
				return true;
			}
			if (ehit.getEntity() instanceof GhostPowerHolder ghost) {
				lines.add(GhostDebugInfo.describe(ehit.getEntity(), ghost));
				return true;
			}
			if (ehit.getEntity() instanceof YoukaiEntity youkai) {
				CharacterInfoClientManager.tooltip(lines, gameTime, youkai);
				return true;
			}
		}
		return false;
	}

	/**
	 * Reputation and party appeal only, as shown by the strange glasses.
	 */
	public static boolean addBrief(Player player, List<Component> lines, long gameTime) {
		if (Minecraft.getInstance().hitResult instanceof EntityHitResult ehit
				&& ehit.getEntity() instanceof YoukaiEntity youkai) {
			CharacterInfoClientManager.briefTooltip(lines, gameTime, youkai);
			return true;
		}
		return false;
	}

}
