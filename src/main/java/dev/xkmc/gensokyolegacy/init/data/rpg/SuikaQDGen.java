package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;

import java.util.List;

/**
 * Ibuki Suika: no structure of her own, so all of it is guest content - the shrine, her only host, and
 * the parties she turns up at. No quests: the visit system suppresses quest starts for a guest.
 * <p>
 * She has no home of her own, so the shrine uses the home greeting; the visit line covers her as a
 * guest elsewhere, and the party line is separate because a party guest greets differently.
 */
public class SuikaQDGen extends QuestDialogData {

	public SuikaQDGen() {
		prefix("suika/chat");
		// The trade line is empty: with no offers in the registry the trade topic is never offered at all
		// (ServerCharacterDialogManager#getInitialConversation), so there is nothing for it to label.
		defaultDialog(GLEntities.IBUKI_SUIKA.get(),
				"Welcome to my turf! Fancy a drinking contest?",
				"Oh? You came too. I'm enjoying a nice little buzz right now.",
				"Yo, I'm here for the feast — you'd better show me a good time.",
				"");
		chats();
	}

	private void chats() {
		prefix("suika/chat_gourd");
		chat("suika/chat_gourd", GLEntities.IBUKI_SUIKA.get(), List.of(),
				starterText("start", "Does the sake in your gourd ever run out?"),
				dialog("talk", "Hehe, this is my prized Ibuki Gourd! There's a sake bug inside that brews endlessly, so it never runs dry no matter how much I drink. It's strong stuff, though — one sip would knock most folks right out~", List.of(YoukaiAnim.TALK_01.trigger()),
						option("talk/end", "That sounds pretty incredible.")),
				CHAT_MISC);

		prefix("suika/chat_party");
		chat("suika/chat_party", GLEntities.IBUKI_SUIKA.get(), List.of(homeBound()),
				starterText("start", "You really seem to love lively gatherings."),
				dialog("talk", "Of course! Gathering and scattering is my specialty — getting everyone together for drinks and noise is what life's all about. If you ever throw a banquet, don't forget to invite me!", AGREE_ANIMS,
						option("talk/end", "I'll be sure to invite you.")),
				CHAT_MISC);
	}

}
