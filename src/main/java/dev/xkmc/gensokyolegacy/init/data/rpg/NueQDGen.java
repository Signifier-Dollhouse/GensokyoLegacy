package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;

import java.util.List;

/**
 * Houjuu Nue: the temple's unknown-form youkai. She has no structure of her own, so she is met at the
 * Myouren Temple and as a party guest.
 */
public class NueQDGen extends QuestDialogData {

	public NueQDGen() {
		prefix("nue/chat");
		defaultDialog(GLEntities.HOUJUU_NUE.get(),
				"Aw, you actually found this place? No fun... What do you want?",
				"You didn't see me, alright? I'm just passing through.",
				"I'm never one to turn down a free meal. Thanks.",
				"Show me what strange trinkets you've got.");

		prefix("nue/chat_identity");
		chat("nue/chat_identity", GLEntities.HOUJUU_NUE.get(), List.of(),
				starterText("start", "Those wings on your back look unusual."),
				dialog("talk", "Hehe, spooked you, didn't I? I'm a youkai of unknown form — what you think you're looking at might just be what your eyes want to see.", List.of(YoukaiAnim.TALK_03.trigger()),
						option("talk/end", "Sounds mysterious.")),
				CHAT_MISC);

		prefix("nue/chat_prank");
		chat("nue/chat_prank", GLEntities.HOUJUU_NUE.get(), List.of(homeBound()),
				starterText("start", "Does Byakuren know you've been sneaking out again?"),
				dialog("talk", "Shh — keep your voice down! Taking a little stroll and startling a few careless folks doesn't break any temple rules, right?", THINK_ANIMS,
						option("talk/end", "I didn't hear a thing.")),
				CHAT_MISC);
	}

}
