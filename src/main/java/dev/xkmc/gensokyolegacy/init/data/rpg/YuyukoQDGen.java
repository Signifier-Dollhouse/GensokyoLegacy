package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;

import java.util.List;

/**
 * Saigyouji Yuyuko: no structure of her own, so all of it is guest content - the greeting, the line
 * she uses as a visit or party guest, and her chats. The trade label stays empty, so it falls back.
 */
public class YuyukoQDGen extends QuestDialogData {

	public YuyukoQDGen() {
		prefix("yuyuko/chat");
		defaultDialog(GLEntities.SAIGYOUJI_YUYUKO.get(),
				"My, my~ I seem to have wandered quite far, and met such a lively friend.",
				"My, it looks like there are plenty of delicious sweets around here~",
				"I never thought I'd receive an invitation from the outside world. "
						+ "Thank you for your hospitality.",
				"");
		chats();
	}

	private void chats() {
		prefix("yuyuko/chat_cherry");
		chat("yuyuko/chat_cherry", GLEntities.SAIGYOUJI_YUYUKO.get(), List.of(homeBound()),
				starterText("start", "Are the cherry blossoms at Hakugyokurou always this lovely?"),
				dialog("talk", "Hehe, spring at Hakugyokurou is always enchanting. When the petals drift down, pairing the view with freshly steeped tea and a few plates of sweets makes it simply heavenly~", List.of(YoukaiAnim.TALK_02.trigger()),
						option("talk/end", "That sounds wonderfully relaxing.")),
				CHAT_MISC);

		prefix("yuyuko/chat_feast");
		chat("yuyuko/chat_feast", GLEntities.SAIGYOUJI_YUYUKO.get(), List.of(),
				starterText("start", "What kind of food do you enjoy most?"),
				dialog("talk", "Whether it's delicate wagashi sweets or a steaming, generous feast, I adore them all~ Though the tastiest meal is always the one shared with good company.", List.of(YoukaiAnim.TALK_01.trigger()),
						option("talk/end", "That suits you perfectly.")),
				CHAT_MISC);
	}

}
