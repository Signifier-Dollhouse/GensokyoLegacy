package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.rpg.action.CompleteQuestAction;
import dev.xkmc.gensokyolegacy.content.rpg.action.StartQuestAction;
import dev.xkmc.gensokyolegacy.content.rpg.condition.HasQuestCompletedCondition;
import dev.xkmc.gensokyolegacy.content.rpg.dialog.SimpleDialogOption;
import dev.xkmc.gensokyolegacy.content.rpg.quest.Quest;
import dev.xkmc.gensokyolegacy.content.rpg.requirement.MeritKillRequirement;
import dev.xkmc.gensokyolegacy.content.rpg.requirement.SubmitItemRequirement;
import dev.xkmc.gensokyolegacy.content.rpg.reward.ExpReward;
import dev.xkmc.gensokyolegacy.content.rpg.reward.ReputationReward;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeOffer;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeRecurrence;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Hijiri Byakuren: the Myouren Temple's spiritual practice chain. Merit is gathered by purging
 * monsters and lost by harming the helpless; the devil's scroll is the reward, and only answers a
 * player who finished the trial.
 *
 * @see "doc/quest/byakuren.md"
 */
public class ByakurenQDGen extends QuestDialogData {

	public static final ResourceLocation QUEST_SPIRITUAL_PRACTICE = GensokyoLegacy.loc("byakuren/spiritual_practice");
	public static final ResourceLocation QUEST_DEVIL_SCROLL = GensokyoLegacy.loc("byakuren/devil_scroll");

	public ByakurenQDGen() {
		chats();
		quests();
		trades();
	}

	private void chats() {
		prefix("byakuren/chat");
		defaultDialog(GLEntities.HIJIRI_BYAKUREN.get(),
				"Welcome to the Myouren Temple. Rest here as long as you need.",
				"A familiar face, even here. The temple's doors are open to all.",
				"Thank you for the invitation. I will not let the food go to waste.",
				"Let's see what the temple has to trade.");

		chat("byakuren/chat", GLEntities.HIJIRI_BYAKUREN.get(), List.of(homeBound()),
				starterText("start", "The temple is quieter than I expected."),
				dialog("hi", "Silence is a rare guest here — the youkai who live under this roof are seldom "
								+ "still. But that is the point of this temple: humans and youkai learning to share a "
								+ "roof, and a meal, without either reaching for a weapon.", THINK_ANIMS,
						option("hi/end", "That sounds like a difficult lesson.")),
				CHAT_MISC);

		prefix("byakuren/chat_scroll");
		chat("byakuren/chat_scroll", GLEntities.HIJIRI_BYAKUREN.get(),
				List.of(homeBound(), hasQuest(QUEST_DEVIL_SCROLL)),
				starterText("start", "This scroll's power is unsettling."),
				dialog("talk", "A devil's scroll is not evil in itself — it is a test. It answers strength "
								+ "of will, and it spends what it borrows. Use it when you must, and never because "
								+ "you can.", THINK_ANIMS,
						option("talk/end", "I will remember that.")),
				CHAT_INFO);

		prefix("byakuren/chat_disciples");
		chat("byakuren/chat_disciples", GLEntities.HIJIRI_BYAKUREN.get(), List.of(homeBound()),
				starterText("start", "What do the disciples at Myouren Temple usually do all day?"),
				dialog("talk", "Sweeping the grounds, chanting sutras, collecting alms — and, inevitably, cleaning up after one another's mischief. Yet seeing them hold back their tempers for each other's sake is the finest practice of all.", List.of(YoukaiAnim.TALK_01.trigger()),
						option("talk/end", "It sounds like a lively, warm place.")),
				CHAT_MISC);

		prefix("byakuren/chat_sutra");
		chat("byakuren/chat_sutra", GLEntities.HIJIRI_BYAKUREN.get(), List.of(),
				starterText("start", "Does spiritual practice always require fighting?"),
				dialog("talk", "Not at all. One draws a blade to end strife, never to seek it. If you hold fast to compassion, even guiding a lost traveler counts as merit.", List.of(YoukaiAnim.THINK_02.trigger()),
						option("talk/end", "I'll take that to heart.")),
				CHAT_MISC);
	}

	private void quests() {
		prefix("byakuren/spiritual_practice");
		questAnims("start", THINK_ANIMS_ALL, "dialog_decline", "dialog_agree");
		questAnims("follow", TALK_ANIMS, "dialog_agree");
		questAnims("complete", List.of("dialog_agree", "dialog_think_02"), null, "dialog_agree");
		quest("byakuren/spiritual_practice", new Quest(GLEntities.HIJIRI_BYAKUREN.get(),
				List.of(homeBound()),
				questTitle("Spiritual Practice"), questDesc("Gather merit for Byakuren: slay 27 zombie-type "
						+ "monsters, 27 skeleton-type monsters and 27 raiders. Harming a passive villager or "
						+ "animal resets your merit."),
				Optional.empty(),
				new TreeMap<>(Map.of(
						"a-zombie", new MeritKillRequirement(reqText("zombie", "Zombie-type monsters"),
								EntityTypeTags.ZOMBIES, 27),
						"b-skeleton", new MeritKillRequirement(reqText("skeleton", "Skeleton-type monsters"),
								EntityTypeTags.SKELETONS, 27),
						"c-raider", new MeritKillRequirement(reqText("raider", "Raiders"),
								EntityTypeTags.RAIDERS, 27)
				)),
				List.of(new ExpReward(200), new ReputationReward(20, 300, 10, 300)),
				start("How can I become stronger?",
						"Strength is not only in the arm. Every monster you put down in defense of the "
								+ "living gathers merit — but merit is spent by cruelty. Harm a peaceful villager "
								+ "or animal, and all of it is lost.",
						"I understand.", "Then go. Twenty-seven of the walking dead, twenty-seven of the "
								+ "rattling dead, and twenty-seven raiders. Return when the merit is complete.",
						"I'll begin.",
						"That is a great deal of work.", "Merit is not gathered in a day. Return when you are "
								+ "willing to begin.",
						"(Leave)"),
				follow("I have returned.",
						"You have returned. Let me see how your practice fares.",
						"Show my merit.", "The count is not yet complete. Do not let your resolve waver — "
								+ "and keep your hands from the helpless.",
						"I'll keep going."),
				complete("I have done as you asked.",
						"Your merit has grown. Let me look at it.",
						"(Let her inspect your merit)",
						"Yes... twenty-seven of each. The merit is complete. You have grown, and not only in strength.",
						"Thank you, Byakuren.")
		));

		prefix("byakuren/devil_scroll");
		questAnims("start", THINK_ANIMS_ALL, "dialog_decline", "dialog_agree");
		questAnims("follow", TALK_ANIMS, "dialog_agree");
		questAnims("complete", TALK_ANIMS, null, "dialog_agree");
		quest("byakuren/devil_scroll", new Quest(GLEntities.HIJIRI_BYAKUREN.get(),
				List.of(homeBound(), new HasQuestCompletedCondition(QUEST_SPIRITUAL_PRACTICE)),
				questTitle("The Devil's Scroll"), questDesc("Bring Byakuren a nether star, nine ghast tears "
						+ "and twenty-seven blaze powder so she can seal a devil's scroll."),
				Optional.empty(),
				new TreeMap<>(Map.of(
						"a-materials", new SubmitItemRequirement(List.of(
								item(Items.NETHER_STAR, 1),
								item(Items.GHAST_TEAR, 9),
								item(Items.BLAZE_POWDER, 27)))
				)),
				List.of(new ExpReward(300), new ReputationReward(30, 300, 20, 300),
						loot("byakuren/devil_scroll", LootTable.lootTable()
								.withPool(lootItem(GLItems.DEVILS_SCROLL.get(), 1)))),
				start("What is the next step?",
						"Merit alone will not arm you. There is a scroll sealed with a devil's power — I can "
								+ "craft it, but the seal demands a nether star, nine ghast tears and twenty-seven "
								+ "blaze powder.",
						"I'll gather them.", "Bring them here. I will bind the seal myself, and the scroll will "
								+ "answer only to one who has completed this trial.",
						"I'll return.",
						"A devil's scroll? I would rather not.", "Then the choice is yours. The scroll is a "
								+ "tool, not a temptation — but only you can decide.",
						"(Leave)"),
				follow("I have returned.",
						"The seal waits. Have you gathered what I asked?",
						"Remind me of the materials.", "One nether star, nine ghast tears, twenty-seven blaze "
								+ "powder. Nothing less will hold.",
						"I'll keep looking."),
				complete("I have done as you asked.",
						"You have returned. Lay the materials before me.",
						"(Hand over the materials)",
						"The seal takes hold... Take it. From this day, the scroll will answer your hand. "
								+ "Do not let its power answer for you.",
						"I will use it well.")
		));
	}

	private void trades() {
		prefix("byakuren");
		// The seal can be remade from the same bill of materials, but a week's work is the most she
		// will bind; the scroll is not something the temple hands out like a talisman.
		trade("process_devil_scroll", new TradeOffer(GLEntities.HIJIRI_BYAKUREN.get(),
				List.of(homeBound(), new HasQuestCompletedCondition(QUEST_DEVIL_SCROLL)),
				new ItemStack(GLItems.DEVILS_SCROLL.get()),
				new TradeRecurrence(1, 168000),
				List.of(item(Items.NETHER_STAR, 1),
						item(Items.GHAST_TEAR, 9),
						item(Items.BLAZE_POWDER, 27))));
	}

	private SimpleDialogOption start(String button, String intro,
									 String accept, String acceptLine, String acceptEnd,
									 String reject, String rejectLine, String rejectEnd) {
		return option("start", button,
				dialog("start/dialog_1", intro, anims("start", 0, THINK_ANIMS),
						option("start/reject", reject, dialog("start/reject/dialog_1", rejectLine,
								anims("start", 1, List.of()), option("start/reject/end", rejectEnd))),
						option("start/accept", accept, new StartQuestAction(),
								dialog("start/accept/dialog_1", acceptLine, anims("start", 2, List.of()),
										option("start/accept/end", acceptEnd)))));
	}

	private SimpleDialogOption follow(String button, String intro, String opt, String optLine, String end) {
		return option("follow_up", button,
				dialog("follow_up/dialog_1", intro, anims("follow", 0, THINK_ANIMS),
						option("follow_up/end", opt, dialog("follow_up/end/dialog_1", optLine,
								anims("follow", 1, List.of()), option("follow_up/end/end", end)))));
	}

	private SimpleDialogOption complete(String button, String intro,
										String complete, String completeLine, String completeEnd) {
		return option("complete", button,
				dialog("complete/dialog_1", intro, anims("complete", 0, AGREE_ANIMS),
						option("complete/handover", complete, new CompleteQuestAction(),
								dialog("complete/handover/dialog_1", completeLine, anims("complete", 2, List.of()),
										option("complete/handover/end", completeEnd)))));
	}

}
