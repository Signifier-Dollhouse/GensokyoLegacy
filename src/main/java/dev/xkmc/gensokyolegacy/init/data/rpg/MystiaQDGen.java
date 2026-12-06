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
				"Welcome! What can I do for you?",
				"I'm learning about everyone's food preferences so I can keep all my customers happy~",
				"Leave it to me! I've been through much tougher trials than this!",
				"Let's see what's on the menu.");

		prefix("mystia/chat_lamprey");
		chat("mystia/chat_lamprey", GLEntities.MYSTIA_LORELEI.get(), List.of(),
				starterText("start", "Why is grilled lamprey so popular at night?"),
				dialog("talk", "Lamprey is great for night blindness! Most people just follow the smell of charcoal smoke and the sound of my singing. After wandering along dark roads all night, who wouldn't want a warm, brightly lit place to rest?", List.of(YoukaiAnim.TALK_01.trigger()),
						option("talk/end", "That does sound tempting.")),
				CHAT_MISC);

		prefix("mystia/chat_night");
		chat("mystia/chat_night", GLEntities.MYSTIA_LORELEI.get(), List.of(homeBound()),
				starterText("start", "Isn't it dangerous running a food stand after dark?"),
				dialog("talk", "I'm a youkai too, you know! The night is my territory. Even with monsters roaming around outside, I can take care of my own stall just fine.", AGREE_ANIMS,
						option("talk/end", "That's impressive.")),
				CHAT_MISC);

		prefix("mystia/chat_singing");
		chat("mystia/chat_singing", GLEntities.MYSTIA_LORELEI.get(), List.of(),
				starterText("start", "Does your singing have any special magic?"),
				dialog("talk", "Hehe! My songs can lift your spirits or lead you hopelessly astray. It all depends on my mood! But don't worry, I only sing cheerful tunes for my regulars!", List.of(YoukaiAnim.TALK_02.trigger()),
						option("talk/end", "Then I'd better be a good regular.")),
				CHAT_MISC);

		prefix("mystia/chat_ingredients");
		chat("mystia/chat_ingredients", GLEntities.MYSTIA_LORELEI.get(), List.of(),
				starterText("start", "Where do you usually get your ingredients?"),
				dialog("talk", "Usually, I go fishing in streams or forage deep in the forest. But ever since the incident, the undead roaming the wilderness have been getting more and more restless. If you have any spare ingredients, I'd be happy to pay a good price for them.", THINK_ANIMS,
						option("talk/end", "I'll take a look.")),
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
				questDesc("Hire Mystia to prepare a feast and tend the grills at your next party."),
				Optional.of(new QuestRecurrence(200)),
				new TreeMap<>(Map.of("a-aid",
						new PartyAidRequirement(reqText("aid", "Let Mystia help at your next party")))),
				List.of(new ExpReward(50), new ReputationReward(30, 100, 0, 200)),
				start(), followUp(), complete()));
	}

	private SimpleDialogOption start() {
		return option("start", "Hire Mystia for the next party (16 coins)",
				dialog("start/dialog_1",
						"You want me to cater your party? Just set up three grills near the table, and I'll bring the ingredients. I'll grill anything I know how to make, all for just sixteen coins! And your guests can help themselves to the food.",
						THINK_ANIMS,
						option("start/reject", "I see. I was just asking.",
								dialog("start/reject/dialog_1",
										"No worries! Come find me whenever you're ready to place an order.",
										List.of(), option("start/reject/end", "(Leave)"))),
						new SimpleDialogOption(
								List.of(new HasCoinsCondition(PartyAid.COST)),
								optionText("start/accept", "Here's the deposit."),
								List.of(new StartQuestPaidAction(PartyAid.COST)),
								Optional.of(dialog("start/accept/dialog_1",
										"Sounds like a deal! Just set up three grills near the table, and I'll be there when the party starts. I won't be able to come if there's nowhere for me to cook!",
										AGREE_ANIMS, option("start/accept/end", "(Leave)")))),
						new SimpleDialogOption(
								List.of(new HasCoinsCondition(PartyAid.COST, true)),
								optionText("start/accept/poor", "I don't have enough money on me right now. Maybe next time."),
								List.of(), Optional.empty())));
	}

	private SimpleDialogOption followUp() {
		return option("follow", "About the party...",
				dialog("follow/dialog_1",
						"Have you set up the three grills near the table yet? I'll head over when the party starts.",
						THINK_ANIMS, option("follow/end", "(Leave)")));
	}

	private SimpleDialogOption complete() {
		return option("complete", "The party went well.",
				dialog("complete/dialog_1",
						"My cooking's pretty good, huh? Come find me again whenever you need me!",
						AGREE_ANIMS, option("complete/end", "(Leave)", new CompleteQuestAction())));
	}

}
