package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeOffer;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeRecurrence;
import dev.xkmc.gensokyolegacy.init.data.structure.GLStructureGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Izayoi Sakuya: no structure of her own, so all of it is visit content gated on {@code visitingAt}
 * (Kourindou, her only host). No quests: a guest can never hand out new work, so one would be dead content.
 */
public class SakuyaQDGen extends QuestDialogData {

	public SakuyaQDGen() {
		prefix("sakuya/chat");
		defaultDialog(GLEntities.IZAYOI_SAKUYA.get(),
				"May I help you?",
				"It's a pleasure to see you here.",
				"It's a nice change to be the guest for once. If you ever find yourself short-handed, I can teach you how to train a proper maid.",
				"Does the Scarlet Devil Mansion sell anything to outsiders?");

		chats();
		trades();
	}

	private void chats() {
		prefix("sakuya/chat_tea");
		chat("sakuya/chat_tea", GLEntities.IZAYOI_SAKUYA.get(), List.of(homeBound()),
				starterText("start", "What's the secret to brewing good black tea?"),
				dialog("talk", "Water temperature, leaf measurement, and steeping time — not one can be neglected. When you can govern the flow of time itself, every cup naturally turns out at its finest.", List.of(YoukaiAnim.THINK.trigger()),
						option("talk/end", "Expected nothing less from a flawless maid.")),
				CHAT_MISC);

		prefix("sakuya/chat_time");
		chat("sakuya/chat_time", GLEntities.IZAYOI_SAKUYA.get(), List.of(),
				starterText("start", "Keeping the Scarlet Devil Mansion in order must be tough."),
				dialog("talk", "Serving the mistress is my duty, never a burden. When one makes proper use of time, even the busiest schedule stays effortlessly spotless.", AGREE_ANIMS,
						option("talk/end", "That's truly impressive.")),
				CHAT_MISC);

		prefix("sakuya/visit_morichika_shop");
		chat("sakuya/visit_morichika_shop_greet", GLEntities.IZAYOI_SAKUYA.get(),
				List.of(visitingAt(GLStructureGen.MORICHIKA_SHOP)),
				starterText("greet", "Does the mansion do its shopping here as well?"),
				dialog("greet", "The young lady's requests are sometimes more than an ordinary shop can satisfy. One always finds something worthwhile here, if the goods are unusual.", TALK_ANIMS,
						option("greet/end", "Understood.")),
				CHAT_DEFAULT);

	}

	private void trades() {
		prefix("sakuya");
		// The only thing she is ever on site to sell; cheap iron, sixteen a day because that is what a
		// maid can keep sharp, so the number is honest rather than balanced.
		trade("offer_iron_dagger", new TradeOffer(GLEntities.IZAYOI_SAKUYA.get(),
				List.of(),
				new ItemStack(GLItems.IRON_DAGGER.get()),
				new TradeRecurrence(16, 24000), List.of(item(Items.IRON_INGOT, 4))));
	}

}