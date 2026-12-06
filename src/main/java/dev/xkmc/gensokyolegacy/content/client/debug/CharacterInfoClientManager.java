package dev.xkmc.gensokyolegacy.content.client.debug;

import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.List;

public class CharacterInfoClientManager {

	static long lastTime = 0;
	static YoukaiEntity lastEntity = null;
	static boolean lastDoor = false;
	static CharacterInfoToClient data;

	public static void tooltip(List<Component> lines, long gameTime, YoukaiEntity youkai) {
		request(lines, gameTime, youkai, false, false);
	}

	public static void doorTooltip(List<Component> lines, long gameTime, YoukaiEntity youkai) {
		request(lines, gameTime, youkai, true, false);
	}

	/**
	 * Only reputation and party appeal, for the strange glasses overlay.
	 */
	public static void briefTooltip(List<Component> lines, long gameTime, YoukaiEntity youkai) {
		request(lines, gameTime, youkai, false, true);
	}

	private static void request(List<Component> lines, long gameTime, YoukaiEntity youkai, boolean door, boolean brief) {
		if (lastEntity != youkai || lastDoor != door) {
			lastTime = 0;
			data = null;
			lastEntity = youkai;
			lastDoor = door;
		}
		if (gameTime > lastTime + 10) {
			lastTime = gameTime;
			if (door) InfoUpdateClientManager.requestDoor(youkai.getUUID());
			else InfoUpdateClientManager.requestCharacter(youkai.getUUID());
		}
		if (data == null) {
			lines.add(GLLang.Info.LOADING.get().withStyle(ChatFormatting.GRAY));
			return;
		}
		lines.addAll(brief ? data.brief() : data.info());
		if (!brief && Minecraft.getInstance().options.advancedItemTooltips) {
			lines.addAll(data.advanced());
		}
	}
}
