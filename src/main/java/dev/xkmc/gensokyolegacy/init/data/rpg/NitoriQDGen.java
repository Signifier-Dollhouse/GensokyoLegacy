package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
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
 * Kawashiro Nitori: no structure of her own, so all of it is visit content gated on {@code visitingAt}
 * (Kourindou, her only host). She trades kappa engineering for coin; a guest can never hand out new work,
 * so there are no quests.
 */
public class NitoriQDGen extends QuestDialogData {

	private static final double DAILY_CHANCE = 0.5;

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
				"Show me your kappa gadgets.");
		chats();
		trades();
	}

	private void chats() {
		prefix("nitori/visit_morichika_shop");
		chat("nitori/visit_morichika_shop_greet", GLEntities.KAWASHIRO_NITORI.get(),
				List.of(visitingAt(GLStructureGen.MORICHIKA_SHOP)),
				starterText("greet", "Showing Rinnosuke another new invention?"),
				dialog("greet", "See this? A water-powered lamp. No fire, no fuel — just a stream and a clever little wheel. ...You want one? It's not for sale. Yet.", TALKS,
						option("greet/why", "Why not?",
								dialog("greet/why_ans", "Because it keeps exploding. Give me a week and a bigger bucket.", TALKS,
										option("greet/end", "I'll check back then.")))),
				CHAT_DEFAULT);

		prefix("nitori/chat_cucumber");
		chat("nitori/chat_cucumber", GLEntities.KAWASHIRO_NITORI.get(), List.of(),
				starterText("start", "Do kappa really love cucumbers that much?"),
				dialog("talk", "Of course! Crisp, refreshing, and packed with water — one bite after a long day of tinkering and the ideas start flowing again. If you ever have spare cucumbers, I'll gladly take them off your hands!", AGREE_ANIMS,
						option("talk/end", "Good to know.")),
				CHAT_MISC);

		prefix("nitori/chat_tech");
		chat("nitori/chat_tech", GLEntities.KAWASHIRO_NITORI.get(), List.of(homeBound()),
				starterText("start", "Did you build all these contraptions yourself?"),
				dialog("talk", "Every last one is a marvel of kappa engineering! From optical camouflage to hydro-powered turbines, there's nothing we can't build — provided it doesn't start belching black smoke during testing.", THINK_ANIMS,
						option("talk/end", "That doesn't sound entirely reassuring...")),
				CHAT_MISC);
	}

	private void trades() {
		prefix("nitori");

		trade("buy_diorite", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_diorite", DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(8, 24000), List.of(item(Items.DIORITE, 32))));
		trade("buy_andesite", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_andesite", DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(8, 24000), List.of(item(Items.ANDESITE, 32))));
		trade("buy_smooth_stone", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_smooth_stone", DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(4, 24000), List.of(item(Items.SMOOTH_STONE, 32))));
		trade("buy_coal", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_coal", DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(16, 24000), List.of(item(Items.COAL, 16))));
		trade("buy_copper", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_copper", DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(16, 24000), List.of(item(Items.COPPER_INGOT, 16))));
		trade("buy_amethyst", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_amethyst", DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(4, 24000), List.of(item(Items.AMETHYST_SHARD, 16))));
		trade("buy_iron", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_iron", DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(16, 24000), List.of(item(Items.IRON_INGOT, 4))));
		trade("buy_redstone", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_redstone", DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(16, 24000), List.of(item(Items.REDSTONE, 4))));
		trade("buy_gold", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_gold", DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(8, 24000), List.of(item(Items.GOLD_INGOT, 2))));
		trade("buy_slime_ball", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_slime_ball", DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(8, 24000), List.of(item(Items.SLIME_BALL, 8))));
		trade("buy_blaze_rod", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_blaze_rod", DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(8, 24000), List.of(item(Items.BLAZE_ROD, 3))));
		trade("buy_echo_shard", new TradeOffer(GLEntities.KAWASHIRO_NITORI.get(),
				List.of(dailyChance("buy_echo_shard", DAILY_CHANCE)),
				GLItems.COIN.asStack(3),
				new TradeRecurrence(4, 24000), List.of(item(Items.ECHO_SHARD, 1))));

		// Everyday engineering supplies: cheap and restocked daily, the things a builder runs out of.
		trade("sell_kappa_bento", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.KAPPA_BENTO.get()),
				new TradeRecurrence(16, 24000), item(GLItems.COIN.get(), 4));

		trade("sell_water_pistol", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.NITORI_WATER_PISTOL.get()),
				new TradeRecurrence(1, 24000), item(GLItems.COIN.get(), 32));
		trade("sell_nitori_wrench", GLEntities.KAWASHIRO_NITORI.get(), new ItemStack(GLItems.NITORI_WRENCH.get()),
				new TradeRecurrence(1, 24000), item(GLItems.COIN.get(), 16));

		// Upgrade shell restocked daily: one coin each, eight a day.
		trade("buy_empty_upgrade", GLEntities.KAWASHIRO_NITORI.get(),
				new ItemStack(GLBackpacks.EMPTY_UPGRADE.get()),
				new TradeRecurrence(8, 24000), item(GLItems.COIN.get(), 1));

		// One a day: the simpler kappa pack, open storage only.
		trade("buy_kappa_backpack", GLEntities.KAWASHIRO_NITORI.get(),
				new ItemStack(GLBackpacks.KAPPA_BACKPACK.asItem()),
				new TradeRecurrence(1, 24000), item(GLItems.COIN.get(), 8));
	}

}
