package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.rpg.condition.SelfReputationCondition;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeOffer;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeRecurrence;
import dev.xkmc.gensokyolegacy.init.data.structure.GLStructureGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Kawashiro Nitori: no structure of her own, so all of it is visit content gated on {@code visitingAt}
 * (Kourindou, her only host). She trades kappa engineering for coin; a guest can never hand out new work,
 * so there are no quests.
 */
public class NitoriQDGen extends QuestDialogData {

	/**
	 * Her rig ships three talk clips, not the shared five; naming the missing two would only cost the
	 * chance of playing nothing.
	 */
	private static final List<String> TALKS = List.of(YoukaiAnim.TALK_01.trigger(),
			YoukaiAnim.TALK_02.trigger(), YoukaiAnim.TALK_03.trigger());

	public NitoriQDGen() {
		prefix("nitori/chat");
		defaultDialog(GLEntities.KAWASHIRO_NITORI.get(),
				"A human? You startled me. I'm Nitori Kawashiro — kappa engineer, the best in Gensokyo.",
				"Oh, it's you. I'm just showing Rinnosuke my newest gadget — don't touch it, it's delicate.",
				"I brought cucumbers. What? Kappa love them. Try one.",
				"Kappa-made gadgets, guaranteed to work. Probably.");
		chats();
		trades();
	}

	private void chats() {
		prefix("nitori/visit_morichika_shop");
		chat("nitori/visit_morichika_shop_greet", GLEntities.KAWASHIRO_NITORI.get(),
				List.of(visitingAt(GLStructureGen.MORICHIKA_SHOP)),
				starterText("greet", "Rinnosuke, this one is a masterpiece, I tell you!"),
				dialog("greet", "See this? A water-powered lamp. No fire, no fuel — just a stream and a clever little wheel. ...You want one? It's not for sale. Yet.", TALKS,
						option("greet/why", "Why not?",
								dialog("greet/why_ans", "Because it keeps exploding. Give me a week and a bigger bucket.", TALKS,
										option("greet/end", "I'll come back then.")))),
				CHAT_DEFAULT);
	}

	private void trades() {
		prefix("nitori");

		trade("buy_diorite", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(8, 24000), item(Items.DIORITE, 32));
		trade("buy_andesite", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(8, 24000), item(Items.ANDESITE, 32));
		trade("buy_smooth_stone", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(4, 24000), item(Items.SMOOTH_STONE, 32));
		trade("buy_coal", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(16, 24000), item(Items.COAL, 16));
		trade("buy_copper", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(16, 24000), item(Items.COPPER_INGOT, 16));
		trade("buy_amethyst", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(4, 24000), item(Items.AMETHYST_SHARD, 16));
		trade("buy_iron", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(16, 24000), item(Items.IRON_INGOT, 4));
		trade("buy_redstone", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(16, 24000), item(Items.REDSTONE, 4));
		trade("buy_gold", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(8, 24000), item(Items.GOLD_INGOT, 2));
		trade("buy_slime_ball", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(8, 24000), item(Items.SLIME_BALL, 8));
		trade("buy_blaze_rod", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(8, 24000), item(Items.BLAZE_ROD, 3));
		trade("buy_echo_shard", GLEntities.KAWASHIRO_NITORI.get(), GLItems.COIN.asStack(3),
				new TradeRecurrence(4, 24000), item(Items.ECHO_SHARD, 1));

		// Everyday engineering supplies: cheap and restocked daily, the things a builder runs out of.
		trade("sell_kappa_bento", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.KAPPA_BENTO.get()),
				new TradeRecurrence(16, 24000), item(GLItems.COIN.get(), 4));
	}

}
