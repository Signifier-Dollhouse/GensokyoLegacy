package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;

import java.util.List;

/**
 * Cirno: her ice nest is a home she can be met at, and she also turns up as a party guest, where she
 * greets the player differently.
 */
public class CirnoQDGen extends QuestDialogData {

	public CirnoQDGen() {
		prefix("cirno/chat");
		defaultDialog(GLEntities.CIRNO.get(),
				"Did you come to play with me?",
				"I'm here to play!",
				"I heard you're treating? Then I won't hold back!",
				"(Trade)");
		chat("cirno/chat", GLEntities.CIRNO.get(), List.of(homeBound()),
				starterText("start", "Your collection is... rather unique."),
				dialog("hi", "These frogs are the proof of my training! Don't worry, I'll thaw them out. They've only been frozen for... a few days now?", THINK_ANIMS_ALL,
						option("hi/end", "I'm a little worried about these little guys' future.")),
				1);

		prefix("cirno/chat_strongest");
		chat("cirno/chat_strongest", GLEntities.CIRNO.get(), List.of(),
				starterText("start", "I heard you're the strongest around here?"),
				dialog("talk", "You bet I am! Cirno, the ice fairy of Misty Lake — the strongest in Gensokyo! Anyone who dares challenge me gets frozen into a popsicle!", AGREE_ANIMS,
						option("talk/end", "Now that's confidence.")),
				CHAT_MISC);

		prefix("cirno/chat_summer");
		chat("cirno/chat_summer", GLEntities.CIRNO.get(), List.of(),
				starterText("start", "Doesn't the heat ever bother you?"),
				dialog("talk", "Hehe, I carry my own chill everywhere I go! If it ever gets too hot, one full-speed lap through the air kicks up a hailstorm — nice and cool!", List.of(YoukaiAnim.TALK_01.trigger()),
						option("talk/end", "A walking air conditioner...")),
				CHAT_MISC);
	}

}
