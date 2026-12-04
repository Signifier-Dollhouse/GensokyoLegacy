package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.content.attachment.party.core.PartyAid;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.rpg.action.CompleteQuestAction;
import dev.xkmc.gensokyolegacy.content.rpg.action.StartQuestPaidAction;
import dev.xkmc.gensokyolegacy.content.rpg.condition.HasCoinsCondition;
import dev.xkmc.gensokyolegacy.content.rpg.dialog.Dialog;
import dev.xkmc.gensokyolegacy.content.rpg.dialog.SimpleDialogOption;
import dev.xkmc.gensokyolegacy.content.rpg.quest.Quest;
import dev.xkmc.gensokyolegacy.content.rpg.quest.QuestRecurrence;
import dev.xkmc.gensokyolegacy.content.rpg.requirement.PartyAidRequirement;
import dev.xkmc.gensokyolegacy.content.rpg.reward.ExpReward;
import dev.xkmc.gensokyolegacy.content.rpg.reward.ReputationReward;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeOffer;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeRecurrence;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Mystia: the night sparrow's grill stand and her paid party aid. The quest's started flag is the
 * receipt for the coins; the actual work happens when the next party finds three grills.
 *
 * @see "doc/design/item/grill.md"
 */
public class MystiaQDGen extends QuestDialogData {

	private static final double DAILY_CHANCE = 0.7;

	public MystiaQDGen() {
		chats();
		trades();
		quests();
	}

	private void chats() {
		prefix("mystia/chat");
		defaultDialog(GLEntities.MYSTIA_LORELEI.get(),
				"Grilled lamprey! Fresh off the grill — well, off the fire, at least.",
				"Back for more? The grill is still warm.",
				"A party? I could use a night off from the stand... if the food is good.",
				"Let's see what's on the menu tonight.");

		prefix("mystia/chat_lamprey");
		chat("mystia/chat_lamprey", GLEntities.MYSTIA_LORELEI.get(), List.of(homeBound()),
				starterText("start", "Does grilled lamprey really cure night blindness?"),
				dialog("talk", "Of course it does! Though the secret isn't just the lamprey — it's my special glaze and heat control. Overcook it, and all you get is fishy char.", List.of(YoukaiAnim.TALK_01.trigger()),
						option("talk/end", "Sounds like there's an art to it.")),
				CHAT_MISC);

		prefix("mystia/chat_singing");
		chat("mystia/chat_singing", GLEntities.MYSTIA_LORELEI.get(), List.of(),
				starterText("start", "I heard your singing makes people lose their way in the dark."),
				dialog("talk", "A night sparrow's signature trick! Don't worry, though — as long as you pay for a skewer, I'll only sing tunes that work up your appetite.", List.of(YoukaiAnim.TALK_02.trigger()),
						option("talk/ask", "That sounds a little like a shakedown...",
								dialog("talk/answer", "Hey, I call it good business! The night roads are dark — a full stomach keeps you on the right path.", AGREE_ANIMS,
										option("talk/answer/end", "Fair enough.")))),
				CHAT_MISC);

		prefix("mystia/chat_ingredients");
		chat("mystia/chat_ingredients", GLEntities.MYSTIA_LORELEI.get(), List.of(),
				starterText("start", "Where do you usually get your ingredients?"),
				dialog("talk", "Lampreys from the streams, mushrooms and wild herbs deep in the woods — though the nights have gotten rough lately. If you've got spare meat or fish, I'll always pay good coin for it.", THINK_ANIMS,
						option("talk/end", "I'll keep an eye out.")),
				CHAT_MISC);
	}

	private void trades() {
		prefix("mystia");
		// Restocking: the stand buys its own ingredients from the player, one daily roll per line.
		buy("beef", Items.BEEF, 3, 8);
		buy("pork", Items.PORKCHOP, 3, 8);
		buy("mutton", Items.MUTTON, 3, 8);
		buy("cod", Items.COD, 4, 8);
		buy("salmon", Items.SALMON, 4, 8);
		buy("brown_mushroom", Items.BROWN_MUSHROOM, 8, 16);
		buy("potato", Items.POTATO, 24, 16);
		buy("coal", Items.COAL, 16, 16);
		buyTag("lamprey", GLTagGen.LAMPREY, 2, 8);

		trade("sell_mystia_fishing_rod", GLEntities.MYSTIA_LORELEI.get(),
				new ItemStack(GLItems.MYSTIA_FISHING_ROD.get()),
				new TradeRecurrence(1, 24000), item(GLItems.COIN.get(), 16));
	}

	private void buy(String id, Item item, int count, int maxStock) {
		trade("buy_" + id, new TradeOffer(GLEntities.MYSTIA_LORELEI.get(),
				List.of(dailyChance("buy_" + id, DAILY_CHANCE)),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(maxStock, 24000), List.of(item(item, count))));
	}

	private void buyTag(String id, TagKey<Item> tag, int count, int maxStock) {
		trade("buy_" + id, new TradeOffer(GLEntities.MYSTIA_LORELEI.get(),
				List.of(),
				new ItemStack(GLItems.COIN.get()),
				new TradeRecurrence(maxStock, 24000), List.of(itemTag(tag, count))));
	}

	private void quests() {
		prefix("mystia/party_aid");
		quest("mystia/party_aid", new Quest(GLEntities.MYSTIA_LORELEI.get(),
				List.of(),
				questTitle("Party Aid"),
				questDesc("Hire Mystia to bring a spread and work the grills at your next party."),
				Optional.of(new QuestRecurrence(200)),
				new TreeMap<>(Map.of("a-aid",
						new PartyAidRequirement(reqText("aid", "Let Mystia help at your next party")))),
				List.of(new ExpReward(50), new ReputationReward(30, 100, 0, 200)),
				start(), followUp(), complete()));
	}

	private SimpleDialogOption start() {
		return option("start", "Hire Mystia for the next party (16 coins)",
				dialog("start/dialog_1",
						"You want me to cater? Set out three grills near the table, and I'll bring a full spread — beef, mutton, pork, potatoes, fish, and a few things only I know how to grill. Sixteen coins, and the food is free for your guests to take.",
						THINK_ANIMS,
						option("start/reject", "Not right now.",
								dialog("start/reject/dialog_1",
										"Suit yourself. The lampreys aren't going anywhere.",
										List.of(), option("start/reject/end", "(Leave)"))),
						new SimpleDialogOption(
								List.of(new HasCoinsCondition(PartyAid.COST)),
								optionText("start/accept", "Here's 16 coins."),
								List.of(new StartQuestPaidAction(PartyAid.COST)),
								Optional.of(dialog("start/accept/dialog_1",
										"Pleasure doing business! Three grills by the table, and I'll be there when the party starts. Don't leave me with nowhere to work.",
										AGREE_ANIMS, option("start/accept/end", "(Leave)")))),
						new SimpleDialogOption(
								List.of(new HasCoinsCondition(PartyAid.COST, true)),
								optionText("start/accept/poor", "I don't have enough cash on me right now, maybe next time."),
								List.of(), Optional.empty())));
	}

	private SimpleDialogOption followUp() {
		return option("follow", "About the party...",
				dialog("follow/dialog_1",
						"Have you set out three grills near the table? I need somewhere to work. I'll find them when the party starts.",
						THINK_ANIMS, option("follow/end", "(Leave)")));
	}

	private SimpleDialogOption complete() {
		return option("complete", "The party's over.",
				dialog("complete/dialog_1",
						"That was a good spread, wasn't it? Come back when you need me again.",
						AGREE_ANIMS, option("complete/end", "(Leave)", new CompleteQuestAction())));
	}

}
