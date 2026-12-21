package dev.xkmc.gensokyolegacy.init.data.loot;

import com.tterrag.registrate.providers.loot.RegistrateLootTableProvider;
import dev.xkmc.gensokyolegacy.content.attachment.party.core.AppealConsumedCondition;
import dev.xkmc.gensokyolegacy.content.attachment.party.core.PartyGift;
import dev.xkmc.gensokyolegacy.content.item.hexbrew.HexBrew;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.GLTalismans;
import dev.xkmc.gensokyolegacy.content.rpg.gift.GiftReturn;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLDecoBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLNaturalBlocks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SeededContainerLoot;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The gift each party guest leaves behind, as a loot table per character at {@code gensokyolegacy:party_gift/<entity
 * type path>}, read by {@link PartyGift}; a datapack replaces one by shipping its own file at the same path, and a
 * character with no file of her own falls back to {@link #DEFAULT}. <p> A table is a ladder of pools, one per
 * generosity step, each one roll, and the appeal the guest consumed picks her rung: every pool is gated by an {@link
 * AppealConsumedCondition} over a band of appeal ({@code min} inclusive, {@code max} exclusive, {@code max <= 0} no
 * ceiling) and the bands tile the range without gap or overlap, so exactly one pool ever answers a roll. <p> A rung is
 * written {@code tier(min, max, …)} and means whatever it is given: bands
 * rather than floors stop the rungs overlapping. How many rungs a character needs, and how far apart, says how much she
 * eats and how steeply her tastes run out. Gating the pool rather than its entries costs one condition test per roll
 * instead of one per entry. <p> Rungs are written out rather than read from a tag, even where the mod has one meaning
 * exactly this ({@code #gensokyolegacy:talisman}, {@code #gensokyolegacy:morichika_offers}): a loot entry names only
 * one item, so a tag is expanded at datagen either way, and the datagen holder lookup hands back tags still being
 * constructed that throw when dereferenced.
 *
 * @see "doc/design/party/send.md"
 */
public class GiftLootGen {
	/**
	 * {@code advancement_reward} because that is the stock param set carrying both halves of the context a gift table
	 * needs: the guest herself, for {@link AppealConsumedCondition}, and an origin.
	 */
	private static final LootContextParamSet SET = LootContextParamSets.ADVANCEMENT_REWARD;

	/**
	 * The even spread a guest with no table of her own falls back to, and no own stock —
	 * so her ladder is three generic rungs and stops, rather than reaching a top one.
	 */
	private static final List<Tier> DEFAULT = List.of(
			tier(0, 50, gift(GLNaturalBlocks.STAR_FLOWER, 10), gift(GLItems.FAIRY_CAKE, 10)),
			tier(50, 100, gift(GLItems.TENGU_SAKE, 10), gift(GLItems.GHOST_SAKE, 10),
					gift(GLItems.FAIRY_CAKE, 10), gift(GLDecoBlocks.STURDY_TEDDY_BEAR, 10)),
			tier(100, 150, gift(GLItems.TENGU_SAKE, 20), gift(GLItems.GHOST_SAKE, 20),
					gift(GLItems.MAGIC_BOOK, 20), gift(GLDecoBlocks.STURDY_TEDDY_BEAR, 20)));

	/**
	 * Which rung of a character's ladder she hands back as a return gift, counted from the bottom.
	 * <p>
	 * The second and not the first: the bottom rung is what she leaves on the table after a whole
	 * visit, and a return gift has to be worth more than that to read as one. Not higher either,
	 * because the top of her ladder should stay something a visit earns rather than something
	 * patience buys.
	 */
	public static final int RETURN_TIER = 1;

	/**
	 * The table Nue's gift UFO rolls from when opened.
	 */
	public static final ResourceLocation UFO_LOOT = GensokyoLegacy.loc("gift/ufo");

	public static void genLoot(RegistrateLootTableProvider pvd) {
		pvd.addLootAction(SET, c -> c.accept(PartyGift.DEFAULT_TABLE, table(DEFAULT)));
		pvd.addLootAction(SET, c -> c.accept(ufoKey(), ufoTable()));
		gift(pvd, "hakurei_reimu", reimu());
		gift(pvd, "cirno", cirno());
		gift(pvd, "kirisame_marisa", marisa());
		gift(pvd, "izayoi_sakuya", sakuya());
		gift(pvd, "alice_margatroid", alice());
		gift(pvd, "morichika_rinnosuke", morichika());
		gift(pvd, "ibuki_suika", suika());
		gift(pvd, "saigyouji_yuyuko", yuyuko());
		gift(pvd, "murasa_minamitsu", minamitsu());
		gift(pvd, "nazrin", nazrin());
		gift(pvd, "houjuu_nue", nue());
		gift(pvd, "kawashiro_nitori", nitori());
		gift(pvd, "mystia_lorelei", mystia());
		returns(pvd, DEFAULT, reimu(), cirno(), marisa(), sakuya(), alice(), morichika(), suika(), yuyuko(),
				minamitsu(), nazrin(), nue(), nitori());
		pvd.addLootAction(SET, c -> c.accept(returnKey("mystia_lorelei"), mystiaReturn()));
	}

	/**
	 * One return table per character, cut from her own ladder rather than restated. {@link #RETURN_TIER}
	 * indexes into the same {@link Tier} lists the party tables are built from, so the two cannot drift.
	 */
	private static void returns(RegistrateLootTableProvider pvd, List<Tier>... ladders) {
		String[] names = {"default", "hakurei_reimu", "cirno", "kirisame_marisa",
				"izayoi_sakuya", "alice_margatroid", "morichika_rinnosuke", "ibuki_suika",
				"saigyouji_yuyuko", "murasa_minamitsu", "nazrin", "houjuu_nue", "kawashiro_nitori"};
		for (int i = 0; i < ladders.length; i++) {
			var name = names[i];
			var table = returnTable(ladders[i]);
			pvd.addLootAction(SET, c -> c.accept(returnKey(name), table));
		}
	}

	private static ResourceKey<LootTable> returnKey(String character) {
		return ResourceKey.create(Registries.LOOT_TABLE,
				ResourceLocation.fromNamespaceAndPath(GensokyoLegacy.MODID, GiftReturn.TABLE_DIR + "/" + character));
	}

	private static ResourceKey<LootTable> ufoKey() {
		return ResourceKey.create(Registries.LOOT_TABLE, UFO_LOOT);
	}

	/**
	 * What a gift UFO opens into: one item, the weights reading as a rarer thing being worth the wait.
	 */
	private static LootTable.Builder ufoTable() {
		var pool = LootPool.lootPool()
				.setRolls(ConstantValue.exactly(1f))
				.setBonusRolls(ConstantValue.exactly(0f));
		pool.add(LootItem.lootTableItem(Items.HEART_OF_THE_SEA).setWeight(1));
		pool.add(LootItem.lootTableItem(Items.DIAMOND).setWeight(2));
		pool.add(LootItem.lootTableItem(Items.NETHERITE_SCRAP).setWeight(2));
		pool.add(LootItem.lootTableItem(GLNaturalBlocks.GOLDEN_LOTUS).setWeight(2));
		pool.add(LootItem.lootTableItem(Items.GOLD_INGOT).setWeight(3));
		return LootTable.lootTable().withPool(pool);
	}

	/**
	 * The one rung, ungated. The band it answers for is what a guest has eaten, and a return gift is
	 * bought with gifts rather than appeal, so carrying the {@link AppealConsumedCondition} over would
	 * leave the pool answering for a number this roll never sets.
	 */
	private static LootTable.Builder returnTable(List<Tier> ladder) {
		Tier rung = ladder.get(Math.min(RETURN_TIER, ladder.size() - 1));
		var pool = LootPool.lootPool()
				.setRolls(ConstantValue.exactly(1f))
				.setBonusRolls(ConstantValue.exactly(0f));
		for (var entry : rung.gifts()) {
			pool.add(lootItem(entry));
		}
		return LootTable.lootTable().withPool(pool);
	}

	private static List<Tier> reimu() {
		return List.of(
				tier(0, 50, gift(GLNaturalBlocks.STAR_FLOWER, 12)),
				tier(50, 100, gift(GLItems.ZUN_BEER, 20),
						gift(GLItems.GHOST_SAKE, 20),
						gift(GLItems.LUCKY_TEA, 40)),
				tier(100, 200, gift(GLTalismans.SPEED_TALISMAN, 10),
						gift(GLTalismans.HYDROPHOBIC_TALISMAN, 10),
						gift(GLTalismans.LAVA_TALISMAN, 10)),
				tier(200, 0, gift(GLTalismans.HEAL_TALISMAN, 20),
						gift(GLTalismans.SHELTER_TALISMAN, 20),
						gift(GLTalismans.LAVA_TALISMAN, 10)));
	}

	private static List<Tier> cirno() {
		return List.of(
				tier(0, 20, gift(GLNaturalBlocks.STAR_FLOWER, 20),
						gift(GLItems.FAIRY_CAKE, 20)),
				tier(20, 40, gift(GLItems.FAIRY_CAKE, 20),
						gift(GLDecoBlocks.STURDY_TEDDY_BEAR, 20),
						gift(GLItems.FROZEN_FROG_COLD, 10),
						gift(GLItems.FROZEN_FROG_WARM, 10),
						gift(GLItems.FROZEN_FROG_TEMPERATE, 10)),
				tier(40, 0, gift(GLItems.FAIRY_ICE_CRYSTAL, 20),
						gift(GLItems.FROZEN_FROG_COLD, 5),
						gift(GLItems.FROZEN_FROG_WARM, 5),
						gift(GLItems.FROZEN_FROG_TEMPERATE, 5))
		);
	}

	private static List<Tier> marisa() {
		return List.of(
				tier(0, 50, gift(GLNaturalBlocks.STAR_FLOWER, 20),
						gift(GLItems.MAGIC_CANDY, 20)),
				tier(50, 100, gift(GLItems.MAGIC_CANDY, 20),
						gift(GLItems.KAPPA_BENTO, 20),
						gift(GLItems.MAGIC_BOOK, 20)),
				tier(100, 200, gift(HexBrew.EXPLOSIVE_HEXBREW.bottle, 10),
						gift(HexBrew.MIASMA_HEXBREW.bottle, 10),
						gift(HexBrew.MUNDANE_HEXBREW.bottle, 10),
						gift(HexBrew.HYPHAE_HEXBREW.bottle, 10)),
				tier(200, 0, gift(HexBrew.HEXBREW_ELIXIR.bottle, 10),
						gift(HexBrew.STARLIGHT_HEXBREW.bottle, 10),
						gift(HexBrew.SHIELD_HEXBREW.bottle, 10)));
	}

	private static List<Tier> sakuya() {
		return List.of(
				tier(0, 50, gift(GLNaturalBlocks.STAR_FLOWER, 20)),
				tier(50, 100, gift(GLItems.TENGU_SAKE, 10),
						gift(GLItems.GHOST_SAKE, 10)),
				tier(100, 400, gift(GLItems.IRON_DAGGER, 10)),
				tier(400, 0, gift(GLItems.DAGGER_GLOVE, 10)));
	}

	private static List<Tier> alice() {
		return List.of(
				tier(0, 50, gift(GLItems.MAGIC_CANDY, 20)),
				tier(50, 100, gift(GLDecoBlocks.STURDY_TEDDY_BEAR, 20),
						gift(GLItems.FANCY_FAN, 20)),
				tier(100, 400, gift(GLItems.DOLL_LANCE, 10)),
				tier(400, 0, gift(GLItems.DOLL, 10)));
	}

	private static List<Tier> morichika() {
		return List.of(
				tier(0, 50, gift(GLNaturalBlocks.STAR_FLOWER, 20)),
				tier(50, 100, gift(GLItems.TENGU_SAKE, 10),
						gift(GLItems.GHOST_SAKE, 10),
						gift(GLItems.FANCY_FAN, 20),
						gift(GLItems.ZUN_BEER, 20),
						gift(GLDecoBlocks.STURDY_TEDDY_BEAR, 20)),
				tier(100, 200, gift(GLItems.STRANGE_GLASSES, 10),
						gift(GLItems.CAT_BELL, 10),
						gift(GLItems.MERMAID_PEARL, 10),
						gift(GLItems.STRAW_HAT, 10)),
				tier(200, 0, gift(GLItems.MINI_HAKKERO_PROTOTYPE, 10),
						gift(GLItems.CENTIPICKAXE, 10),
						gift(GLItems.DOWSER, 10),
						gift(GLItems.BONE_FLUTE, 10)));
	}

	/**
	 * An oni leaves you with drink, and only drink, and she is not fussy about which kind: her ladder is short and the
	 * top rung is her own gourd rather than an expensive bottle, the one thing she carries and the one thing still
	 * giving after she has gone. The middle rung is wide because she eats and drinks more than most, and a band as
	 * narrow as the ones below it would be walked past in one sitting.
	 */
	private static List<Tier> suika() {
		return List.of(
				tier(0, 50, gift(GLNaturalBlocks.STAR_FLOWER, 20)),
				tier(50, 400, gift(GLItems.TENGU_SAKE, 20),
						gift(GLItems.GHOST_SAKE, 20)),
				tier(400, 0, gift(GLItems.IBUKI_GOURD, 10)));
	}

	/**
	 * Yuyuko is the same high table as Suika, but her own stock sits one rung above:
	 * a whole evening of appeal has to pass 2000 before she parts with her fan. The dango
	 * rung sits beneath the fan, where a guest has eaten enough for the sweet to be worth
	 * handing over but not enough for the fan.
	 */
	private static List<Tier> yuyuko() {
		return List.of(
				tier(0, 500, gift(GLNaturalBlocks.STAR_FLOWER, 20)),
				tier(500, 1000, gift(GLItems.GHOST_SAKE, 20),
						gift(GLItems.TENGU_SAKE, 20),
						gift(GLItems.FANCY_FAN, 20),
						gift(GLDecoBlocks.STURDY_TEDDY_BEAR, 20)),
				tier(1000, 2000, gift(GLItems.GHOST_DANGO, 10)),
				tier(2000, 0, gift(GLItems.YUYUKO_FAN, 10)));
	}

	/**
	 * A ship ghost parts with her own anchor only after a whole evening has passed a thousand appeal;
	 * the long middle rung is drink, the one thing she is always willing to share.
	 */
	private static List<Tier> minamitsu() {
		return List.of(
				tier(0, 50, gift(GLNaturalBlocks.STAR_FLOWER, 20)),
				tier(50, 1000, gift(GLItems.TENGU_SAKE, 20),
						gift(GLItems.GHOST_SAKE, 20),
						gift(GLItems.ZUN_BEER, 20)),
				tier(1000, 0, gift(GLItems.MINAMITSU_ANCHOR, 10)));
	}

	/**
	 * A dowser parts with her treasure basket once an evening passes 500 appeal; the middle rung is
	 * what her dowsers turned up, so the band below the basket is a find rather than a drink.
	 */
	private static List<Tier> nazrin() {
		return List.of(
				tier(0, 50, gift(GLNaturalBlocks.STAR_FLOWER, 20)),
				tier(50, 500, gift(Items.GOLD_INGOT, 20),
						gift(Items.EMERALD, 20),
						gift(Items.DIAMOND, 10),
						gift(GLItems.MERMAID_PEARL, 20)),
				tier(500, 0, gift(GLBlocks.TREASURE_BASKET, 10)));
	}

	/**
	 * Nue parts with her trident on the same thousand-appeal rung. Her middle rung is not drink but a
	 * UFO that opens into one looted item, so the band below the trident is a draw rather than a drink.
	 */
	private static List<Tier> nue() {
		return List.of(
				tier(0, 50, gift(GLNaturalBlocks.STAR_FLOWER, 20)),
				tier(50, 500, ufo(20)),
				tier(500, 0, gift(GLItems.NUE_TRIDENT, 10)));
	}

	/**
	 * A kappa parts with her mining gadget once an evening passes 500 appeal; the middle rung is the
	 * lunch she is always happy to share, and the pearl a find from the river.
	 */
	private static List<Tier> nitori() {
		return List.of(
				tier(0, 50, gift(GLNaturalBlocks.STAR_FLOWER, 20)),
				tier(50, 200, gift(GLItems.KAPPA_BENTO, 20),
						gift(GLItems.TENGU_SAKE, 10),
						gift(GLItems.GHOST_SAKE, 10)),
				tier(200, 500, gift(GLItems.NITORI_WRENCH, 10)),
				tier(500, 0, gift(GLItems.NITORI_WATER_PISTOL, 10)));
	}

	/**
	 * A night sparrow leaves her own menu behind, cheapest skewer first: mushroom at the bottom, squid
	 * above it, and the lamprey she is known for at the top.
	 */
	private static List<Tier> mystia() {
		return List.of(
				tier(0, 50, gift(GLItems.GRILLED_MUSHROOM, 20)),
				tier(50, 500, gift(GLItems.GRILLED_SQUID, 20)),
				tier(500, 0, gift(GLItems.GRILLED_LAMPREY, 10)));
	}

	/**
	 * Mystia returns her whole menu rather than one rung of it, plus the plain rice ball she keeps
	 * behind the counter, so a gift back is always something from her stand.
	 */
	private static LootTable.Builder mystiaReturn() {
		var pool = LootPool.lootPool()
				.setRolls(ConstantValue.exactly(1f))
				.setBonusRolls(ConstantValue.exactly(0f));
		for (Tier tier : mystia()) {
			for (Entry entry : tier.gifts()) {
				pool.add(lootItem(entry));
			}
		}
		pool.add(lootItem(gift(GLItems.RICE_BALL, 20)));
		return LootTable.lootTable().withPool(pool);
	}

	/**
	 * Her rungs.
	 */
	private static void gift(RegistrateLootTableProvider pvd, String character, List<Tier> tiers) {
		pvd.addLootAction(SET, c -> c.accept(key(character), table(tiers)));
	}

	private static ResourceKey<LootTable> key(String character) {
		return ResourceKey.create(Registries.LOOT_TABLE,
				ResourceLocation.fromNamespaceAndPath(GensokyoLegacy.MODID, PartyGift.TABLE_DIR + "/" + character));
	}

	/**
	 * One pool per rung, each answering only for its own band of appeal, so exactly one of them ever runs its roll. A
	 * guest served past the top rung stays there and keeps drawing from the top pool rather than falling off the end of
	 * the ladder — which is what the open-ended {@code max} of {@code 0} buys.
	 */
	private static LootTable.Builder table(List<Tier> ladder) {
		var table = LootTable.lootTable();
		for (Tier tier : ladder) {
			table.withPool(pool(tier));
		}
		return table;
	}

	/**
	 * One pool, one roll: a gift is always exactly one item, and how good an item she can reach is what the appeal
	 * buys. The condition is on the pool rather than on its entries, so a rung that fails costs one test instead of one
	 * per entry.
	 */
	private static LootPool.Builder pool(Tier tier) {
		var pool = LootPool.lootPool()
				.setRolls(ConstantValue.exactly(1f))
				.setBonusRolls(ConstantValue.exactly(0f))
				.when(() -> new AppealConsumedCondition(tier.min, tier.max));
		for (var entry : tier.gifts()) {
			pool.add(lootItem(entry));
		}
		return pool;
	}

	/**
	 * One entry, with whatever components it carries. The UFO's loot table is a component rather than a
	 * distinct item, so it has to ride on the loot entry itself.
	 */
	private static LootItem.Builder<?> lootItem(Entry entry) {
		var ans = LootItem.lootTableItem(entry.item()).setWeight(entry.weight());
		if (entry.function() != null) ans.apply(entry.function());
		return ans;
	}

	/**
	 * One rung of a character's ladder: the band of appeal it answers for, and what she is willing to hand over while
	 * standing in it.
	 *
	 * @param min appeal that opens the rung, inclusive
	 * @param max appeal that closes it, exclusive; {@code 0} or less means it never closes
	 */
	private record Tier(List<Entry> gifts, int min, int max) {
	}

	/**
	 * One gift: what it is and how likely she is to pick it.
	 */
	private record Entry(Item item, int weight, @Nullable LootItemFunction.Builder function) {
	}

	/**
	 * A rung of some width, holding what she will hand over over that whole band.
	 */
	private static Tier tier(int min, int max, Entry... gifts) {
		return new Tier(List.of(gifts), min, max);
	}

	private static Entry gift(ItemLike item, int weight) {
		return new Entry(item.asItem(), weight, null);
	}

	/**
	 * One UFO of a random colour, each opening into one item out of {@link #UFO_LOOT}. The colour is
	 * cosmetic, so the weight is split three ways, rounded down.
	 */
	private static Entry[] ufo(int weight) {
		int each = Math.max(1, weight / 3);
		return new Entry[]{
				ufo(GLItems.BLUE_UFO.get(), each),
				ufo(GLItems.RED_UFO.get(), each),
				ufo(GLItems.GREEN_UFO.get(), each)
		};
	}

	private static Entry ufo(Item item, int weight) {
		return new Entry(item, weight, SetComponentsFunction.setComponent(DataComponents.CONTAINER_LOOT,
				new SeededContainerLoot(ufoKey(), 0L)));
	}

}
