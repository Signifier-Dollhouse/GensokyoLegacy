package dev.xkmc.gensokyolegacy.init.data;

import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import com.tterrag.registrate.providers.RegistrateAdvancementProvider;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.GLTalismans;
import dev.xkmc.gensokyolegacy.content.trigger.FeedCharacterTrigger;
import dev.xkmc.gensokyolegacy.content.trigger.JoonLotteryTrigger;
import dev.xkmc.gensokyolegacy.content.trigger.PartyAppealTrigger;
import dev.xkmc.gensokyolegacy.content.trigger.PartyStartTrigger;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.biome.biomes.GapBiomeGen;
import dev.xkmc.gensokyolegacy.init.data.biome.biomes.MagicalForestBiomeGen;
import dev.xkmc.gensokyolegacy.init.data.biome.biomes.MyourenTempleBarrensBiomeGen;
import dev.xkmc.gensokyolegacy.init.data.biome.biomes.SakuraForestBiomeGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLCriteriaTriggers;
import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture;
import dev.xkmc.l2core.serial.advancements.AdvancementGenerator;
import dev.xkmc.l2core.serial.advancements.CriterionBuilder;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.*;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.Optional;

public class GLAdvGen {
	public static final ResourceLocation KOISHI_FIRST = GensokyoLegacy.loc("koishi_first");
	public static final ResourceLocation KOISHI_HAT = GensokyoLegacy.loc("main/koishi_hat");
	public static final ResourceLocation SUWAKO_HAT = GensokyoLegacy.loc("main/suwako_hat");

	public static final ResourceLocation WELCOME = GensokyoLegacy.loc("main/welcome");
	public static final ResourceLocation ENTER_HAKUREI_SHRINE = GensokyoLegacy.loc("main/enter_hakurei_shrine");
	public static final ResourceLocation ENTER_MARISA_HOUSE = GensokyoLegacy.loc("main/enter_marisa_house");
	public static final ResourceLocation ENTER_MORICHIKA_SHOP = GensokyoLegacy.loc("main/enter_morichika_shop");
	public static final ResourceLocation ENTER_ALICE_HOUSE = GensokyoLegacy.loc("main/enter_alice_house");
	public static final ResourceLocation ENTER_MYOUREN_TEMPLE = GensokyoLegacy.loc("main/enter_myouren_temple");
	public static final ResourceLocation ENTER_MYSTIA_HOUSE = GensokyoLegacy.loc("main/enter_mystia_house");

	public static final ResourceLocation ALCHEMY = GensokyoLegacy.loc("main/alchemy");
	public static final ResourceLocation OBTAIN_DOLL_GLOVE = GensokyoLegacy.loc("main/obtain_doll_glove");
	public static final ResourceLocation FEED_FAIRY = GensokyoLegacy.loc("main/feed_fairy");
	public static final ResourceLocation OBTAIN_GARLAND = GensokyoLegacy.loc("main/obtain_garland");
	public static final ResourceLocation OBTAIN_TALISMAN = GensokyoLegacy.loc("main/obtain_talisman");
	public static final ResourceLocation OBTAIN_MINI_HAKKERO = GensokyoLegacy.loc("main/obtain_mini_hakkero");
	public static final ResourceLocation OBTAIN_MINI_HAKKERO_REPAIRED = GensokyoLegacy.loc("main/obtain_mini_hakkero_repaired");
	public static final ResourceLocation OBTAIN_STRANGE_GLASSES = GensokyoLegacy.loc("main/obtain_strange_glasses");
	public static final ResourceLocation OBTAIN_CAT_BELL = GensokyoLegacy.loc("main/obtain_cat_bell");
	public static final ResourceLocation OBTAIN_CENTIPICKAXE = GensokyoLegacy.loc("main/obtain_centipickaxe");
	public static final ResourceLocation OBTAIN_DOWSER = GensokyoLegacy.loc("main/obtain_dowser");
	public static final ResourceLocation OBTAIN_MERMAID_PEARL = GensokyoLegacy.loc("main/obtain_mermaid_pearl");
	public static final ResourceLocation JOON_LOTTERY_WIN = GensokyoLegacy.loc("main/joon_lottery_win");
	public static final ResourceLocation OBTAIN_SEALING_POT = GensokyoLegacy.loc("main/obtain_sealing_pot");
	public static final ResourceLocation OBTAIN_GAP_PORTAL = GensokyoLegacy.loc("main/obtain_gap_portal");
	public static final ResourceLocation OBTAIN_BORDER_UMBRELLA = GensokyoLegacy.loc("main/obtain_border_umbrella");
	public static final ResourceLocation OBTAIN_BROOM = GensokyoLegacy.loc("main/obtain_broom");
	public static final ResourceLocation OBTAIN_IRON_DAGGER = GensokyoLegacy.loc("main/obtain_iron_dagger");
	public static final ResourceLocation OBTAIN_DAGGER_GLOVE = GensokyoLegacy.loc("main/obtain_dagger_glove");
	public static final ResourceLocation OBTAIN_FAIRY_ICE_CRYSTAL = GensokyoLegacy.loc("main/obtain_fairy_ice_crystal");
	public static final ResourceLocation OBTAIN_FROZEN_FROG = GensokyoLegacy.loc("main/obtain_frozen_frog");
	public static final ResourceLocation OBTAIN_WINGS = GensokyoLegacy.loc("main/obtain_wings");
	public static final ResourceLocation OBTAIN_TREASURE_BASKET = GensokyoLegacy.loc("main/obtain_treasure_basket");
	public static final ResourceLocation OBTAIN_ANCHOR = GensokyoLegacy.loc("main/obtain_anchor");
	public static final ResourceLocation OBTAIN_TREASURE_TOWER = GensokyoLegacy.loc("main/obtain_treasure_tower");
	public static final ResourceLocation OBTAIN_NUE_TRIDENT = GensokyoLegacy.loc("main/obtain_nue_trident");
	public static final ResourceLocation OBTAIN_DEVILS_SCROLL = GensokyoLegacy.loc("main/obtain_devils_scroll");
	public static final ResourceLocation OBTAIN_NITORI_WRENCH = GensokyoLegacy.loc("main/obtain_nitori_wrench");
	public static final ResourceLocation OBTAIN_KAPPA_BACKPACK = GensokyoLegacy.loc("main/obtain_kappa_backpack");
	public static final ResourceLocation OBTAIN_NITORI_BACKPACK = GensokyoLegacy.loc("main/obtain_nitori_backpack");
	public static final ResourceLocation OBTAIN_WATER_PISTOL = GensokyoLegacy.loc("main/obtain_water_pistol");
	public static final ResourceLocation OBTAIN_MYSTIA_FISHING_ROD = GensokyoLegacy.loc("main/obtain_mystia_fishing_rod");

	public static final ResourceLocation GRAVESTONE_SUMMON = GensokyoLegacy.loc("main/gravestone_summon");
	public static final ResourceLocation BIND_GHOST = GensokyoLegacy.loc("main/bind_ghost");
	public static final ResourceLocation OBTAIN_YUYUKO_FAN = GensokyoLegacy.loc("main/obtain_yuyuko_fan");
	public static final ResourceLocation OBTAIN_SPIRITUAL_TOOL = GensokyoLegacy.loc("main/obtain_spiritual_tool");
	public static final ResourceLocation JIZO_RESTORE = GensokyoLegacy.loc("main/jizo_restore");
	public static final ResourceLocation GAIN_SPIRITUAL = GensokyoLegacy.loc("main/gain_spiritual");

	public static final ResourceLocation PARTY = GensokyoLegacy.loc("main/party");
	public static final ResourceLocation GRAND_BANQUET = GensokyoLegacy.loc("main/grand_banquet");
	public static final ResourceLocation NEVER_ENDING_FESTIVAL = GensokyoLegacy.loc("main/never_ending_festival");
	public static final ResourceLocation PARTY_WITH_MYSTIA = GensokyoLegacy.loc("main/party_with_mystia");

	/**
	 * The criterion both feed advancements share, built off the entity type rather than the food: the dish is always
	 * whatever {@code FairyFeedModule} already accepted. <p> The entity half has to name every fairy that can be fed,
	 * since the trigger fires for whoever carries that module and the criterion would otherwise throw her out; Cirno is
	 * fed on the same two tiers, so both count here. A direct holder set rather than a tag, because the list is closed
	 * - one more entity for whoever next teaches a fairy to eat.
	 */
	private static Criterion<FeedCharacterTrigger.TriggerInstance> fedAFairy() {
		var fairies = HolderSet.direct(
				GLEntities.PLAIN_FAIRY.get().builtInRegistryHolder(),
				GLEntities.CIRNO.get().builtInRegistryHolder());
		return FeedCharacterTrigger.TriggerInstance.usedItem(GLCriteriaTriggers.FEED_FAIRY, null,
				EntityPredicate.Builder.entity().entityType(new EntityTypePredicate(fairies)).build(), null);
	}

	/**
	 * One of the items counts, which {@link CriterionBuilder#items} cannot express - it asks for all of them at once.
	 * Only for items that are variants of one thing, where which variant turned up is not the advancement's business.
	 */
	private static CriterionBuilder anyItem(Item... items) {
		var builder = CriterionBuilder.or();
		for (var item : items) {
			builder.add(InventoryChangeTrigger.TriggerInstance.hasItems(item));
		}
		return builder;
	}

	public static void genAdv(RegistrateAdvancementProvider pvd) {
		pvd.accept(Advancement.Builder.advancement().addCriterion("koishi_first",
				GLCriteriaTriggers.KOISHI_FIRST.get().createCriterion(new PlayerTrigger.TriggerInstance(Optional.empty()))
		).build(KOISHI_FIRST));

		var gen = new AdvancementGenerator(pvd, GensokyoLegacy.MODID);
		var tab = gen.new TabBuilder("main");
		// The biomes are the usual way in, but fairies also spawn outside them, so feeding
		// one already counts; OR rather than a second root, to keep the same root node.
		var root = tab.root("welcome", GLItems.BORDER_UMBRELLA.get(),
				CriterionBuilder.or()
						.add(PlayerTrigger.TriggerInstance.located(
								LocationPredicate.Builder.location().setBiomes(HolderSet.direct(
										resolveBiome(pvd, MagicalForestBiomeGen.KEY),
										resolveBiome(pvd, SakuraForestBiomeGen.KEY),
										resolveBiome(pvd, MyourenTempleBarrensBiomeGen.KEY),
										resolveBiome(pvd, GapBiomeGen.KEY)))))
						.add(fedAFairy()),
				"Welcome to Gensokyo", "Find your way in this new world");
		root.add((id, builder, conditions) -> builder.rewards(
				AdvancementRewards.Builder.loot(ResourceKey.create(Registries.LOOT_TABLE,
						GensokyoLegacy.loc("tools_guide"))).build()));
		var hakurei = root.create("enter_hakurei_shrine", Items.CHERRY_SAPLING,
				CriterionBuilder.one(PlayerTrigger.TriggerInstance.located(
						LocationPredicate.Builder.inStructure(resolve(pvd, "hakurei_shrine")))),
				"Hakurei Shrine", "Enter the Hakurei Shrine");
		var marisaHouse = root.create("enter_marisa_house", Items.RED_MUSHROOM_BLOCK,
				CriterionBuilder.one(PlayerTrigger.TriggerInstance.located(
						LocationPredicate.Builder.inStructure(resolve(pvd, "marisa_house")))),
				"Kirisame House", "Enter Marisa's house in the Magical Forest");
		var mystiaHouse = root.create("enter_mystia_house", GLItems.GRILLED_LAMPREY.get(),
				CriterionBuilder.one(PlayerTrigger.TriggerInstance.located(
						LocationPredicate.Builder.inStructure(resolve(pvd, "mystia_house")))),
				"Mystia's House", "Visit Mystia's house in the Sakura Forest");
		mystiaHouse.create("obtain_mystia_fishing_rod", GLItems.MYSTIA_FISHING_ROD.get(),
						CriterionBuilder.item(GLItems.MYSTIA_FISHING_ROD.get()),
						"Night Sparrow's Fishing Rod", "Obtain a Night Sparrow's Fishing Rod")
				.type(AdvancementType.TASK, false, false, false)
				// Hangs beside the fishing rod: hiring her is what her own house visit unlocks, not the rod.
				.create("party_with_mystia", GLBlocks.GRILL.asItem(),
						CriterionBuilder.one(PartyStartTrigger.TriggerInstance.started(
								GLCriteriaTriggers.PARTY_START, null, true)),
						"Catered Party", "Start a party with Mystia's help")
				.type(AdvancementType.GOAL, true, true, false);
		var morichika = root.create("enter_morichika_shop", GLItems.COIN.get(),
				CriterionBuilder.one(PlayerTrigger.TriggerInstance.located(
						LocationPredicate.Builder.inStructure(resolve(pvd, "morichika_shop")))),
				"Kourindou", "Enter Morichika's shop in the Magical Forest");
		var wrench = morichika.create("obtain_nitori_wrench", GLItems.NITORI_WRENCH.get(),
						CriterionBuilder.item(GLItems.NITORI_WRENCH.get()),
						"Nitori's Wrench", "Obtain Nitori's Wrench")
				.type(AdvancementType.TASK, false, false, false);
		// Her own storage line, hanging off the wrench: the simple kappa pack before the full one.
		wrench.create("obtain_kappa_backpack", GLBackpacks.KAPPA_BACKPACK.asItem(),
						CriterionBuilder.item(GLBackpacks.KAPPA_BACKPACK.asItem()),
						"Kappa Backpack", "Obtain a Kappa Backpack")
				.type(AdvancementType.TASK, true, true, false)
				.create("obtain_nitori_backpack", GLBackpacks.NITORI_BACKPACK.asItem(),
						CriterionBuilder.item(GLBackpacks.NITORI_BACKPACK.asItem()),
						"Nitori's Backpack", "Obtain Nitori's Backpack")
				.type(AdvancementType.TASK, true, true, false);
		wrench.create("obtain_water_pistol", GLItems.NITORI_WATER_PISTOL.get(),
						CriterionBuilder.item(GLItems.NITORI_WATER_PISTOL.get()),
						"Water Pistol", "Obtain a Water Pistol")
				.type(AdvancementType.TASK, false, false, false)
				// Hidden until unlocked: the page it gates explains the straw hat Morichika sells, so
				// the frog that receives it is the right place to reveal the hat behind the trade.
				.create("suwako_hat", GLItems.SUWAKO_HAT.get(),
						CriterionBuilder.player(GLCriteriaTriggers.SUWAKO_WEAR.get()),
						"Suwako Hat", "Give a frog a straw hat")
				.type(AdvancementType.TASK, false, false, true);
		// Entry.create() parents to the builder it is called on, so both hang off alchemy
		// itself - chaining them off one another would bury the broom under the sealing pot.
		marisaHouse.create("alchemy", GLBlocks.ALCHEMY_POT.asItem(),
						CriterionBuilder.item(GLBlocks.ALCHEMY_POT.asItem()),
						"Alchemy Pot", "Obtain an Alchemy Pot")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_sealing_pot", GLBlocks.SEALING_POT.asItem(),
						CriterionBuilder.item(GLBlocks.SEALING_POT.asItem()),
						"Sealing Pot", "Obtain a Sealing Pot")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_broom", GLItems.BROOM.get(),
						CriterionBuilder.item(GLItems.BROOM.get()),
						"Flying Broom", "Obtain a Flying Broom")
				.type(AdvancementType.TASK, false, false, false)
				// Hidden until unlocked: it only gates the Patchouli page for the hat Koishi drops.
				.create("koishi_hat", GLItems.KOISHI_HAT.get(),
						CriterionBuilder.player(GLCriteriaTriggers.KOISHI_HAT.get()),
						"Mr. Hat", "Obtain Mr. Hat")
				.type(AdvancementType.TASK, false, false, true);
		// Purple is the last of Alice's seven dyes, and the glove she weaves
		// them into hangs off this branch rather than off Marisa's alchemy pot.
		root.create("enter_alice_house", Items.PURPLE_DYE,
						CriterionBuilder.one(PlayerTrigger.TriggerInstance.located(
								LocationPredicate.Builder.inStructure(resolve(pvd, "alice_house")))),
						"Margatroid Cottage", "Enter Alice's house in the Magical Forest")
				.create("obtain_doll_glove", GLItems.DOLL_GLOVE.get(),
						CriterionBuilder.item(GLItems.DOLL_GLOVE.get()),
						"Doll Glove", "Obtain the Seven-Colored Doll Glove")
				.type(AdvancementType.TASK, false, false, false)
				// The head is Alice's first gadget, so it hangs beside the glove rather than opening a
				// branch of its own; the book entry it unlocks is filed under the special items instead.
				.create("obtain_sekibanki_head", GLItems.SEKIBANKI_HEAD.get(),
						CriterionBuilder.item(GLItems.SEKIBANKI_HEAD.get()),
						"Sekibanki's Head", "Obtain Sekibanki's Head")
				.type(AdvancementType.TASK, false, false, false);
		// Hangs off the root rather than off one of the four houses: a fairy is found
		// in the woods, not behind a door, so there is no structure to hang it under.
		root.create("feed_fairy", GLItems.FAIRY_CAKE.get(),
						CriterionBuilder.one(fedAFairy()),
						"Fairy Feeding", "Feed a fairy")
				.type(AdvancementType.TASK, true, true, false)
				// A garland is the fairy's own thank-you for a welcomed meal, so it hangs between the meal
				// and the wings that copy her.
				.create("obtain_garland", GLItems.FAIRY_GARLAND_HAT.get(),
						CriterionBuilder.item(GLItems.FAIRY_GARLAND_HAT.get()),
						"Fairy Garland", "Receive a garland from a fairy")
				.type(AdvancementType.TASK, false, false, false)
				// Ice wings are cut from crystals and fairy wings from dust, so either one answers the same question
				// and there is nothing to hang the other under. The icon is the ice pair: it is the better one.
				.create("obtain_wings", GLItems.ICE_WINGS.get(),
						anyItem(GLItems.ICE_WINGS.asItem(), GLItems.FAIRY_WINGS.asItem()),
						"Wings", "Obtain a pair of wings")
				.type(AdvancementType.TASK, false, false, false)
				// Feeding a Cirno a cake buys the crystal, and the crystal is what freezes a frog - so the frog hangs
				// under the crystal rather than beside it, and both of them under feeding, the step that needs a fairy.
				.create("obtain_fairy_ice_crystal", GLItems.FAIRY_ICE_CRYSTAL.get(),
						CriterionBuilder.item(GLItems.FAIRY_ICE_CRYSTAL.get()),
						"Fairy Ice Crystal", "Obtain a Fairy Ice Crystal")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_frozen_frog", GLItems.FROZEN_FROG_TEMPERATE.get(),
						anyItem(GLItems.FROZEN_FROG_COLD.asItem(), GLItems.FROZEN_FROG_WARM.asItem(),
								GLItems.FROZEN_FROG_TEMPERATE.asItem()),
						"Frozen Frog", "Obtain a Frozen Frog")
				.type(AdvancementType.TASK, false, false, false);
		// The party chain is its own branch: the letter is the entry point, and the two bigger
		// feats hang off the first party rather than off any one house.
		root.create("party", GLItems.INVITATION_LETTER.get(),
						CriterionBuilder.one(PartyStartTrigger.TriggerInstance.started(
								GLCriteriaTriggers.PARTY_START, null, null)),
						"Small Gathering", "Start a party")
				.type(AdvancementType.TASK, true, true, false)
				.create("grand_banquet", GLItems.GRILLED_LAMPREY.get(),
						CriterionBuilder.one(PartyStartTrigger.TriggerInstance.started(
								GLCriteriaTriggers.PARTY_START, MinMaxBounds.Ints.atLeast(8), null)),
						"Grand Banquet", "Start a party of 8 or more characters")
				.type(AdvancementType.GOAL, true, true, false)
				.create("never_ending_festival", Items.CAKE,
						CriterionBuilder.one(PartyAppealTrigger.TriggerInstance.served(
								GLCriteriaTriggers.PARTY_APPEAL, MinMaxBounds.Ints.atLeast(10000))),
						"Never-Ending Festival", "Have 10000 appeal consumed in a single party")
				.type(AdvancementType.CHALLENGE, true, true, false);
		// The ghost chain starts at the grave: the offering is what brings a stray into the world,
		// and the flute is the next step that keeps it.
		root.create("gravestone_summon", GLFurniture.GRAVESTONE.asItem(),
						CriterionBuilder.player(GLCriteriaTriggers.GRAVESTONE_SUMMON.get()),
						"Grave Offering", "Summon a ghost with an offering at a gravestone")
				.type(AdvancementType.TASK, true, true, false)
				.create("bind_ghost", GLItems.BONE_FLUTE.get(),
						CriterionBuilder.player(GLCriteriaTriggers.BIND_GHOST.get()),
						"Bone Flute", "Bind a wild ghost with a bone flute")
				.type(AdvancementType.TASK, true, true, false)
				.create("obtain_yuyuko_fan", GLItems.YUYUKO_FAN.get(),
						CriterionBuilder.item(GLItems.YUYUKO_FAN.get()),
						"Yuyuko's Fan", "Obtain Yuyuko's Fan")
				.type(AdvancementType.TASK, true, true, false);
		// Spiritual power is its own branch: the fan and the anchor both carry a pool, so the icon
		// is the anchor and the tag keeps future carriers from needing a second advancement.
		root.create("obtain_spiritual_tool", GLItems.MINAMITSU_ANCHOR.get(),
						CriterionBuilder.item(GLTagGen.SPIRITUAL_TOOLS),
						"Spiritual Tool", "Obtain a tool that holds spiritual power")
				.type(AdvancementType.TASK, true, true, false)
				.create("jizo_restore", GLFurniture.JIZO.asItem(),
						CriterionBuilder.player(GLCriteriaTriggers.JIZO_RESTORE.get()),
						"Jizo's Blessing", "Restore spiritual power at a Jizo statue")
				.type(AdvancementType.TASK, true, true, false)
				.create("gain_spiritual", GLItems.GOLDEN_LOTUS_TEA.get(),
						CriterionBuilder.one(EffectsChangedTrigger.TriggerInstance.hasEffects(
								MobEffectsPredicate.Builder.effects().and(GLEffects.SPIRITUAL))),
						"Spiritual Surge", "Gain the Spiritual effect")
				.type(AdvancementType.TASK, true, true, false);
		hakurei.create("obtain_talisman", GLTalismans.HEAL_TALISMAN.get(),
						CriterionBuilder.item(GLTagGen.TALISMAN),
						"Paper Talismans", "Obtain a paper talisman")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_gap_portal", GLBlocks.GAP_PORTAL.asItem(),
						CriterionBuilder.item(GLBlocks.GAP_PORTAL.asItem()),
						"Gap Portal", "Obtain a Gap Portal")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_border_umbrella", GLItems.BORDER_UMBRELLA.get(),
						CriterionBuilder.item(GLItems.BORDER_UMBRELLA.get()),
						"Border Umbrella", "Obtain a Border Umbrella")
				.type(AdvancementType.TASK, false, false, false);
		// The repaired copy hangs off the prototype rather than continuing the
		// Morichika chain: it comes from Marisa's bench, not from his shelf.
		morichika.create("obtain_mini_hakkero", GLItems.MINI_HAKKERO_PROTOTYPE.get(),
						CriterionBuilder.item(GLItems.MINI_HAKKERO_PROTOTYPE.get()),
						"Mini Hakkero", "Obtain a Mini Hakkero Prototype")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_mini_hakkero_repaired", GLItems.MINI_HAKKERO.get(),
						CriterionBuilder.item(GLItems.MINI_HAKKERO.get()),
						"Mini Hakkero [Repaired]", "Have Marisa repair your Mini Hakkero")
				.type(AdvancementType.TASK, false, false, false);
		// The bell hangs off the glasses rather than off the hakkero: it is
		// Morichika's stock too, and the glasses are what you wear to find it.
		morichika.create("obtain_strange_glasses", GLItems.STRANGE_GLASSES.get(),
						CriterionBuilder.item(GLItems.STRANGE_GLASSES.get()),
						"Strange Glasses", "Obtain the Strange Glasses")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_cat_bell", GLItems.CAT_BELL.get(),
						CriterionBuilder.item(GLItems.CAT_BELL.get()),
						"Cat Bell", "Obtain a Cat Bell")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_centipickaxe", GLItems.CENTIPICKAXE.get(),
						CriterionBuilder.item(GLItems.CENTIPICKAXE.get()),
						"Centipeck", "Obtain a Centipeck")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_dowser", GLItems.DOWSER.get(),
						CriterionBuilder.item(GLItems.DOWSER.get()),
						"Dowser", "Obtain Nazrin's Dowser")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_mermaid_pearl", GLItems.MERMAID_PEARL.get(),
						CriterionBuilder.item(GLItems.MERMAID_PEARL.get()),
						"Mermaid's Pearl", "Obtain a Mermaid's Pearl")
				.type(AdvancementType.TASK, false, false, false)
				.create("joon_lottery_win", GLItems.COIN.get(),
						CriterionBuilder.one(JoonLotteryTrigger.TriggerInstance.won(
								GLCriteriaTriggers.JOON_LOTTERY_WIN, MinMaxBounds.Ints.atLeast(64))),
						"Jackpot!", "Win 64 coins from Joon's lottery")
				.type(AdvancementType.CHALLENGE, true, true, true);
		morichika.create("obtain_iron_dagger", GLItems.IRON_DAGGER.get(),
						CriterionBuilder.item(GLItems.IRON_DAGGER.get()),
						"Iron Dagger", "Obtain an Iron Dagger")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_dagger_glove", GLItems.DAGGER_GLOVE.get(),
						CriterionBuilder.item(GLItems.DAGGER_GLOVE.get()),
						"Dagger Glove", "Obtain a Dagger Glove")
				.type(AdvancementType.TASK, false, false, false);
		// The temple's own chain: the basket is Nazrin's loot, the anchor is Minamitsu's, and the
		// tower and trident follow from what the two of them keep in the temple.
		root.create("enter_myouren_temple", GLFurniture.MYOUREN_DONATION_BOX.asItem(),
						CriterionBuilder.one(PlayerTrigger.TriggerInstance.located(
								LocationPredicate.Builder.inStructure(resolve(pvd, "myouren_temple")))),
						"Myouren Temple", "Enter the Myouren Temple")
				.type(AdvancementType.TASK, false, false, false)
				.create("obtain_treasure_basket", GLBlocks.TREASURE_BASKET.asItem(),
						CriterionBuilder.item(GLBlocks.TREASURE_BASKET.asItem()),
						"Treasure Basket", "Obtain a Treasure Basket")
				.type(AdvancementType.TASK, true, true, false)
				.create("obtain_anchor", GLItems.MINAMITSU_ANCHOR.get(),
						CriterionBuilder.item(GLItems.MINAMITSU_ANCHOR.get()),
						"Minamitsu's Anchor", "Obtain Minamitsu's Anchor")
				.type(AdvancementType.TASK, true, true, false)
				.create("obtain_treasure_tower", GLItems.TREASURE_TOWER.get(),
						CriterionBuilder.item(GLItems.TREASURE_TOWER.get()),
						"Treasure Tower", "Obtain a Treasure Tower")
				.type(AdvancementType.TASK, true, true, false)
				.create("obtain_nue_trident", GLItems.NUE_TRIDENT.get(),
						CriterionBuilder.item(GLItems.NUE_TRIDENT.get()),
						"Nue's Trident", "Obtain Nue's Trident")
				.type(AdvancementType.TASK, true, true, false)
				// The scroll comes from Byakuren's merit quest, past the temple the trident is kept in.
				.create("obtain_devils_scroll", GLItems.DEVILS_SCROLL.get(),
						CriterionBuilder.item(GLItems.DEVILS_SCROLL.get()),
						"Devil's Scroll", "Obtain the Devil's Scroll")
				.type(AdvancementType.CHALLENGE, true, true, false);
		root.finish();
	}

	private static Holder<Biome> resolveBiome(RegistrateAdvancementProvider pvd, ResourceKey<Biome> key) {
		return pvd.resolve(key);
	}

	private static Holder<Structure> resolve(RegistrateAdvancementProvider pvd, String id) {
		return pvd.resolve(ResourceKey.create(Registries.STRUCTURE, GensokyoLegacy.loc(id)));
	}

}
