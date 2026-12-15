package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.rpg.condition.SelfReputationCondition;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeOffer;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeRecurrence;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Murasa Minamitsu: no structure of her own, so all of it is guest content — the greeting, the party
 * line, and the one thing a ship ghost can spare once the player is trusted.
 */
public class MinamitsuQDGen extends QuestDialogData {

	public MinamitsuQDGen() {
		prefix("minamitsu/chat");
		defaultDialog(GLEntities.MINAMITSU.get(),
				"Welcome to Myouren Temple. What brings you here?",
				"What a coincidence. I'm out running errands — what do you need?",
				"It's lively here. Thank you for inviting me to eat.",
				"Do you have anything for sale?");
		chats();
		trades();
	}

	private void chats() {
		prefix("minamitsu/chat_anchor");
		chat("minamitsu/chat_anchor", GLEntities.MINAMITSU.get(), List.of(),
				starterText("start", "Doesn't carrying that heavy anchor everywhere wear you out?"),
				dialog("talk", "Haha, this anchor came from my beloved sunken ship — we're practically inseparable now. Heavy as it looks, it swings like a dream!", AGREE_ANIMS,
						option("talk/end", "Spoken like a true ship captain.")),
				CHAT_MISC);

		prefix("minamitsu/chat_voyage");
		chat("minamitsu/chat_voyage", GLEntities.MINAMITSU.get(), List.of(homeBound()),
				starterText("start", "Have you gotten used to life at the temple?"),
				dialog("talk", "It's a long way from the open sea, sure, but Byakuren saved us all. Not having to drift through storms anymore and staying together with the crew feels mighty reassuring.", List.of(YoukaiAnim.TALK_02.trigger()),
						option("talk/end", "You all really cherish this place.")),
				CHAT_MISC);
	}

	private void trades() {
		prefix("minamitsu");
		// The anchor costs a whole anvil and a heart of the sea, so it is a weekly offer rather than
		// something a player can stock up on in one visit.
		trade("offer_anchor", new TradeOffer(GLEntities.MINAMITSU.get(),
				List.of(new SelfReputationCondition(80)),
				new ItemStack(GLItems.MINAMITSU_ANCHOR.get()),
				new TradeRecurrence(1, 168000),
				List.of(item(Items.CHAIN, 18), item(Items.ANVIL, 3), item(Items.HEART_OF_THE_SEA, 1))));
	}

}
