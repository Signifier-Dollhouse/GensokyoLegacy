package dev.xkmc.gensokyolegacy.init.data.rpg;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.rpg.action.GiftReturnAction;
import dev.xkmc.gensokyolegacy.content.rpg.condition.GiftReturnCondition;
import dev.xkmc.gensokyolegacy.content.rpg.dialog.SimpleDialogOption;
import dev.xkmc.gensokyolegacy.content.rpg.gift.GiftReturn;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What a character does about a gift: the three lines she answers it with, and the chat she hands one
 * back in once the player has given her enough. The last is an override rather than a topic, so it
 * costs no starter line of its own. Every character is listed here rather than in a generator of its
 * own because all of them are the same shape.
 * <p>
 * The plain acceptance is optional: a character with no line of her own reuses her like line, which is
 * what the gift path did before the third reaction existed.
 *
 * @see "doc/design/structure/gift.md"
 */
public class GiftQDGen extends QuestDialogData {

	public GiftQDGen() {
		var leave = giftLeave();
		var talk05 = List.of(YoukaiAnim.TALK_05.trigger());
		var talk03 = List.of(YoukaiAnim.TALK_03.trigger());
		// An accepted gift answered with a talk clip rather than her agree clip
		var talkNeutral = new Variant(null, null, TALK_ANIMS);
		pair("reimu", GLEntities.REIMU.get(), leave, talkNeutral, talk05, 10,
				"Why are you giving me things all of a sudden... but I do like it, so I'll keep it.",
				"Didn't expect a gift. Thanks.",
				"Ugh, what's this? Take it away, take it away.",
				"Here — this is a thank-you for the gifts. Don't read anything into it.",
				"...Thanks. I'll take it, then.");
		pair("marisa", GLEntities.MARISA.get(), leave, talkNeutral, TALK_ANIMS, 12,
				"Wow, you really get me. I love this!",
				"Hehe, thanks! I'll take it, then.",
				"Er, I just remembered something's on the stove. Hold on to this one, will you?",
				"Ta-da! I picked this out myself. Hope it's useful!",
				"What a surprise!");
		pair("morichika", GLEntities.MORICHIKA.get(), leave, talkNeutral, TALK_ANIMS, 9,
				"How did you know I liked this? I'll accept your kind offer, then.",
				"You're too kind — bringing a gift to my shop. I'm quite flattered.",
				"Er, the shop has no room for this. You take it back, customer.",
				"Thanks for your patronage lately. I picked this out for you — do come again.",
				"Thank you. I'll be sure to visit.");
		pair("alice", GLEntities.ALICE.get(), leave,
				new Variant("I'll be sure to come by.", "All right, then.", TALK_ANIMS), talk05, 12,
				"What a curious thing. I'll keep it — you must come try my red tea sometime.",
				"Thank you for the gift. I'll accept it, then.",
				"Mm, thank you, but I'm afraid I can't accept this one.",
				"I've prepared a little something in return. It's not much, but it's yours.",
				"How thoughtful. Thank you.");
		pair("sakuya", GLEntities.IZAYOI_SAKUYA.get(), leave, talkNeutral, TALK_ANIMS, 8,
				"This looks like something the young lady would like. I'll take it.",
				"I may have no use for it, but I'll accept your kindness all the same.",
				"I'm sorry, Scarlet Devil Mansion has no use for this. Please keep it.",
				"Take this, with the young lady's compliments. It is only a small thing.",
				"You're too kind.");
		pair("cirno", GLEntities.CIRNO.get(), leave, TALK_ANIMS, 10,
				"You're so nice! I really like this!",
				"A present? Then I'll take it~",
				"I don't like this one. You keep it.",
				"I found this outside! It's yours now. Come play with me again, okay?",
				"It's a date! I'll come find you.");
		pair("suika", GLEntities.IBUKI_SUIKA.get(), leave, talkNeutral, TALK_ANIMS, 15,
				"Now you're talking — you know what we like, so I won't be shy about it~",
				"Looks pretty ordinary, but it's the thought that counts. I'll take it.",
				"Hey hey, I don't take just anything. Think it over before you hand it over.",
				"This does nothing for me, so I'm giving it to you. Come drink with me again~",
				"My tolerance isn't great, so go easy on me!");
		pair("yuyuko", GLEntities.SAIGYOUJI_YUYUKO.get(), leave, TALK_ANIMS, 10,
				"Such a delicate gift. I'm delighted — thank you.",
				"Another gift? You're too kind. I'll accept it, then.",
				"I'm sorry, but I can't accept this one.",
				"This is for you. I hope you'll like it too.",
				"Thank you, I like it.");
		pair("minamitsu", GLEntities.MINAMITSU.get(), leave, TALK_ANIMS, 10,
				"You have a good eye. I'll take it, then.",
				"A gift? Don't mind if I do.",
				"I've no use for this. You'd better keep it.",
				"Here — I hauled this up a while back, it's yours.",
				"You're too kind.");
		pair("nue", GLEntities.HOUJUU_NUE.get(), leave, talk03, 10,
				"Thank you. I like this one.",
				"For me? Thank you.",
				"This is still too much of a mystery to me. You'd better keep it.",
				"Take this. Don't ask me where it came from.",
				"Mm. I'll take it.");
		pair("nazrin", GLEntities.NAZRIN.get(), leave, talk03, 10,
				"Where did you find this treasure? Are you really giving it to me? You're so kind!",
				"I can feel the thought behind it. I'll take the gift.",
				"I don't collect this sort of thing. You'd better keep it for yourself.",
				"Here — I dug this up on the way. It's yours.",
				"Thanks. I'll take it.");
		pair("nitori", GLEntities.KAWASHIRO_NITORI.get(), leave, talk03, 10,
				"Oh! You actually have good taste. I'll take it — thanks!",
				"For me? Huh. Well, I won't say no.",
				"What am I supposed to do with this? You keep it.",
				"Here — I made this myself. Don't tell anyone I gave it away.",
				"Really? Thanks!");
		reactions("byakuren", GLEntities.HIJIRI_BYAKUREN.get(), leave,
				"Such a thoughtful gesture — I will gladly accept this on behalf of everyone at the temple.",
				"An offering is measured by sincerity, not price. Thank you for your kindness.",
				"A monastic has no place accepting something like this. Please, keep it.");
		reactions("mystia", GLEntities.MYSTIA_LORELEI.get(), leave,
				"Whoa, this is good stuff! Gives me ideas for tonight's menu — thanks!",
				"For me? Hehe, don't mind if I do!",
				"I can't grill this and I can't sing to it. Better keep it yourself.");
	}

	/**
	 * A character who answers a gift but never owes one back: the three reactions without the return
	 * chat or a table, which is what a threshold of zero means to the gift module.
	 */
	private void reactions(String name, EntityType<?> type, SimpleDialogOption leave,
						   String like, String neutral, String dislike) {
		prefix(name + "/gift");
		var liked = namedDialogKey("like", rawText(name + "/gift/dialog/like", like),
				List.of(YoukaiAnim.LIKE.trigger()), leave);
		var plain = namedDialogKey("neutral", rawText(name + "/gift/dialog/neutral", neutral),
				List.of(YoukaiAnim.AGREE.trigger()), leave);
		var disliked = namedDialogKey("dislike", rawText(name + "/gift/dialog/dislike", dislike),
				List.of(YoukaiAnim.DISLIKE.trigger()), leave);
		giftDialog(type, liked, plain, disliked, 0, null);
	}

	/**
	 * What one character's reactions say that the shared shape does not: a leave line of her own on a
	 * reaction, or talk clips instead of her agree clip on a plain acceptance. A null field keeps the
	 * shared one.
	 */
	private record Variant(@Nullable String likeLeave, @Nullable String dislikeLeave,
						   @Nullable List<String> neutralAnims) {
		private static final Variant NONE = new Variant(null, null, null);
	}

	/**
	 * One character's three reactions, plus the chat she returns a gift in.
	 * <p>
	 * {@code threshold} is her own ceiling: the most one gift is currently worth to her, read off the
	 * {@code gift_data} and {@code gift_preference} datamaps, so that no single gift buys a return on
	 * its own. It is hers rather than one figure for the mod because a gift is worth a factor times a
	 * base favor, and the factors differ enough that a shared number would be either out of reach for
	 * Sakuya or trivially passed by Suika. Raising a favor or a factor past it and it has to follow.
	 * <p>
	 * {@code neutral} is null for a character with no line of her own: her like line answers an
	 * ordinary gift as well, which is what she did before the third reaction existed.
	 * <p>
	 * The text key is spelled whole rather than left to {@code dialog}, which would repeat the prefix:
	 * {@code <char>/gift/dialog/<variant>}, not {@code .../gift/<char>/gift/...}.
	 */
	private void pair(String name, EntityType<?> type, SimpleDialogOption leave, List<String> returnAnims,
					  int threshold, String like, @Nullable String neutral, String dislike,
					  String giveBack, String takeIt) {
		pair(name, type, leave, Variant.NONE, returnAnims, threshold, like, neutral, dislike, giveBack, takeIt);
	}

	private void pair(String name, EntityType<?> type, SimpleDialogOption leave, Variant variant,
					  List<String> returnAnims, int threshold, String like, @Nullable String neutral,
					  String dislike, String giveBack, String takeIt) {
		prefix(name + "/gift");
		var likeLeave = variant.likeLeave() == null ? leave : option("like/leave", variant.likeLeave());
		var dislikeLeave = variant.dislikeLeave() == null ? leave : option("dislike/leave", variant.dislikeLeave());
		var neutralAnims = variant.neutralAnims() == null ? List.of(YoukaiAnim.AGREE.trigger())
				: variant.neutralAnims();
		// Named rather than inlined: the gift data map holds them as holders, since which of the
		// three plays is decided by the data map entry, not by the dialog tree.
		var liked = namedDialogKey("like", rawText(name + "/gift/dialog/like", like),
				List.of(YoukaiAnim.LIKE.trigger()), likeLeave);
		var plain = neutral == null ? liked : namedDialogKey("neutral",
				rawText(name + "/gift/dialog/neutral", neutral), neutralAnims, leave);
		var disliked = namedDialogKey("dislike", rawText(name + "/gift/dialog/dislike", dislike),
				List.of(YoukaiAnim.DISLIKE.trigger()), dislikeLeave);
		// An override, not a weight: a gift owed is owed whatever the player came to ask about, so she
		// hands it over on sight and no topic list is shown until the bank is empty again.
		// All talk clips where the edited data asks for variety; a plain TALK_05 otherwise: Suika's rig
		// folds every slot onto her two talk clips, so naming the fifth there would play nothing.
		overrideChat(name + "/gift", type, List.of(new GiftReturnCondition()),
				dialogKey("return", rawText(name + "/gift/dialog/return", giveBack),
						returnAnims,
						option("return/take", takeIt, new GiftReturnAction())));
		giftDialog(type, liked, plain, disliked, threshold,
				GensokyoLegacy.loc(GiftReturn.TABLE_DIR + "/" + tablePath(type)));
	}

	/**
	 * The folder name a character's return table sits under, which is her entity type's path — the
	 * same path {@code PartyGift} files its own tables under.
	 */
	private String tablePath(EntityType<?> type) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
	}

}