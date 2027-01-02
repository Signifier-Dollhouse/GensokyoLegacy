package dev.xkmc.gensokyolegacy.init.data;

import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import com.tterrag.registrate.providers.RegistrateItemTagsProvider;
import com.tterrag.registrate.providers.RegistrateTagsProvider;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.structure.GLStructureTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLDecoBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLNaturalBlocks;
import dev.xkmc.l2library.init.data.L2TagGen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.Tags;


public class GLTagGen {

	public static final TagKey<Item> CURRENCY = item("currency");
	/**
	 * What a fairy takes as food. 1.20.1 has no common cookie or cooked-meat tag, so both are ours.
	 */
	public static final TagKey<Item> COOKIE_FOOD = item("cookie_food");
	public static final TagKey<Item> COOKED_MEAT = item("cooked_meat");
	public static final TagKey<Item> CUSHIONS = item("cushions");
	public static final TagKey<Item> NOREN = item("noren");
	public static final TagKey<Item> STRIPED_NOREN = item("striped_noren");
	public static final TagKey<Item> WAVY_NOREN = item("wavy_noren");
	public static final TagKey<Item> LONG_NOREN = item("long_noren");
	public static final TagKey<Item> CARTONS = item("cartons");
	public static final TagKey<Item> HUGE_MUSHROOM = item("huge_mushroom");

	public static final TagKey<Item> TOUHOU_HAT = item("touhou_hat");

	public static final TagKey<Item> TALISMAN = item("talisman");
	public static final TagKey<Item> UFO = item("ufo");

	/**
	 * The talisman papers themselves, without the folded charm every one of them turns into.
	 */
	public static final TagKey<Item> TALISMAN_PAPERS = item("talisman_papers");

	public static final TagKey<Item> MORICHIKA_OFFERS = item("morichika_offers");
	/**
	 * Gear the wrench repairs although its repair material is not an ingot.
	 */
	public static final TagKey<Item> WRENCH_REPAIRABLE = item("wrench_repairable");

	/**
	 * Handle-backed gadgets: pickup magnet, flight and air tank. Not shared between aliases.
	 */

	/**
	 * Shared upgrades stored with the contents: stacking, fluid tanks and their capacity.
	 *
	 * @see "doc/design/item/backpack_upgrades.md"
	 */
	public static final TagKey<Item> BACKPACK_UPGRADE = item("backpack_upgrade");

	/**
	 * The doll items the sewing machine repairs or re-sews.
	 */
	public static final TagKey<Item> DOLL = item("doll");

	/**
	 * Backpacks the sewing machine accepts in its prototype slot.
	 */
	public static final TagKey<Item> BACKPACK = item("backpack");

	/**
	 * What the sewing machine's thread slot accepts: mystical thread and plain string.
	 */
	public static final TagKey<Item> SEWING_THREAD = item("sewing_thread");

	/**
	 * Catches the night sparrow's rod keeps. Plain fish plus the crabs Youkai's Feasts injects into the
	 * fishing table, which are not in {@link ItemTags#FISHES}.
	 */
	public static final TagKey<Item> MYSTIA_FISHING_ROD_VALID = item("mystia_fishing_rod_valid");

	/**
	 * Raw lamprey Mystia buys: ours plus Youkai's Feasts' and the older Youkai's Homecoming's.
	 */
	public static final TagKey<Item> LAMPREY = item("lamprey");

	private static final TagKey<Item> RAW_EEL = TagKey.create(Registries.ITEM,
			ResourceLocation.fromNamespaceAndPath("c", "foods/raw_eel"));
	private static final TagKey<Item> FORGE_RAW_EEL = TagKey.create(Registries.ITEM,
			ResourceLocation.fromNamespaceAndPath("forge", "raw_fishes/eel"));
	private static final TagKey<Item> DIET_PROTEINS = TagKey.create(Registries.ITEM,
			ResourceLocation.fromNamespaceAndPath("diet", "proteins"));

	/**
	 * The gifts among {@link #MORICHIKA_OFFERS}: what the gift box can contain.
	 */
	public static final TagKey<Item> MORICHIKA_GIFTS = item("morichika_gifts");

	/**
	 * Items carrying a {@code spiritual_power_max} component, so an advancement can ask for any of them.
	 */
	public static final TagKey<Item> SPIRITUAL_TOOLS = item("spiritual_tools");

	/**
	 * The player-facing spell card items, distinct from danmaku_api's own {@code preset_spell}.
	 */
	public static final TagKey<Item> SPELL_CARD = item("spell_card");

	/**
	 * The inspection tools: the debug wands and glasses, the structure wand and the party wand.
	 */
	public static final TagKey<Item> DEBUG_ITEMS = item("debug_items");

	/**
	 * Items the mod website must not list: {@link #DEBUG_ITEMS} and {@link #SPELL_CARD}, which are
	 * not obtainable in normal play.
	 */
	public static final TagKey<Item> WEBSITE_HIDDEN = item("website_hidden");

	/**
	 * Mirrors of the furniture block tags below, under the same id. Consumers that never see the block
	 * registry, like the patchouli guide or another mod's item-only checks, need the item registry copy.
	 */
	public static final TagKey<Item> TABLE_ITEM = item("table");
	public static final TagKey<Item> CHAIR_ITEM = item("chair");
	public static final TagKey<Item> STOOL_ITEM = item("stool");
	public static final TagKey<Item> SLIDING_DOOR_ITEM = item("sliding_door");
	public static final TagKey<Item> PLANK_WALL_ITEM = item("plank_wall");
	public static final TagKey<Item> TILE_VARIANTS_ITEM = item("tile_variants");

	public static final TagKey<Block> VERTICAL_SLAB = block("vertical_slab");
	public static final TagKey<Block> TEMPLATE_TRUNK = block("template_trunk");

	/**
	 * Tables, all of them. {@link #LARGE_TABLE} covers the wooden dining tables only and drives how
	 * neighbouring tables merge, so it stays separate.
	 */
	public static final TagKey<Block> TABLE = block("table");
	public static final TagKey<Block> LARGE_TABLE = block("large_table");
	public static final TagKey<Block> CHAIR = block("chair");
	public static final TagKey<Block> STOOL = block("stool");

	/**
	 * Tables a party may be laid out on. Built from {@link #LARGE_TABLE} rather than
	 * {@link #TABLE}, which also carries {@code tea_table} and {@code magic_table}.
	 */
	public static final TagKey<Block> PARTY_TABLE = block("party_table");
	/**
	 * Seats a guest may take. Chairs are a hard requirement for a party.
	 */
	public static final TagKey<Block> PARTY_SEAT = block("party_seat");

	public static final TagKey<Block> SLIDING_DOOR = block("sliding_door");
	public static final TagKey<Block> PLANK_WALL = block("plank_wall");

	/**
	 * Every tile block, plus the stairs, slab and vertical slab cut from it.
	 */
	public static final TagKey<Block> TILE_VARIANTS = block("tile_variants");

	public static final TagKey<EntityType<?>> FLESH_SOURCE = entity("flesh_source");
	public static final TagKey<EntityType<?>> YOUKAI_IGNORE = entity("youkai_ignore");

	public static final TagKey<EntityType<?>> SKULL_SOURCE = entity("drops_skeleton_skull");
	public static final TagKey<EntityType<?>> WITHER_SOURCE = entity("drops_wither_skull");
	public static final TagKey<EntityType<?>> ZOMBIE_SOURCE = entity("drops_zombie_head");
	public static final TagKey<EntityType<?>> CREEPER_SOURCE = entity("drops_creeper_head");
	public static final TagKey<EntityType<?>> PIGLIN_SOURCE = entity("drops_piglin_head");

	public static final TagKey<EntityType<?>> UMBRELLA_CAPTURE_BLACKLIST = entity("umbrella_capture_blacklist");

	/**
	 * Entities a fairy-feeding advancement accepts: every kind that carries a feeding module.
	 */
	public static final TagKey<EntityType<?>> FEEDABLE_FAIRIES = entity("feedable_fairies");
	/**
	 * Zombie-like mobs for the "exterminate zombies" quest requirement; vanilla has no such tag on 1.20.1.
	 */
	public static final TagKey<EntityType<?>> ZOMBIES = entity("zombies");

	public static final TagKey<EntityType<?>> CARRYON_BLACKLIST = TagKey.create(Registries.ENTITY_TYPE,
			new ResourceLocation("carryon", "entity_blacklist"));

	private static void addTiles(RegistrateTagsProvider.IntrinsicImpl<Block> pvd, TagKey<Block> tag) {
		for (var set : GLDecoBlocks.TILE_SETS) {
			pvd.addTag(tag).add(set.block.get(), set.stairs.get(), set.slab.get(), set.vertical.get());
		}
	}

	private static void addTiles(RegistrateItemTagsProvider pvd, TagKey<Item> tag) {
		for (var set : GLDecoBlocks.TILE_SETS) {
			pvd.addTag(tag).add(set.block.get().asItem(), set.stairs.get().asItem(),
					set.slab.get().asItem(), set.vertical.get().asItem());
		}
	}

	public static void onBlockTagGen(RegistrateTagsProvider.IntrinsicImpl<Block> pvd) {
		GLStructureTagGen.genBlockTag(pvd);
		// trunk blocks of vegetation templates: may sink into dirt and are extended down to the ground
		pvd.addTag(TEMPLATE_TRUNK).addTag(BlockTags.LOGS).add(Blocks.MUSHROOM_STEM,
				GLNaturalBlocks.CYAN_MUSHROOM_STEM.get(), GLNaturalBlocks.PURPLE_MUSHROOM_STEM.get(),
				GLNaturalBlocks.RED_MUSHROOM_STEM.get());
		addTiles(pvd, TILE_VARIANTS);
		genPartyTag(pvd);
	}

	/**
	 * The party table and seat tags. <p> Generated, not hand-written: our own tables and seats come from the tags they
	 * already belong to. Youkai's Feasts' dining tables and chairs go in as optional entries, which is what keeps that
	 * mod optional, and it uses the same 11 wood names we do. <p> There is deliberately no {@code party_food} tag. Food
	 * is decided entirely in code, by whether a handler recognises the block and finds something worth eating in it;
	 * the {@code party_food} data map only revalues such a block and cannot make one.
	 */
	private static void genPartyTag(RegistrateTagsProvider.IntrinsicImpl<Block> pvd) {
		pvd.addTag(PARTY_TABLE).addTag(LARGE_TABLE);
		pvd.addTag(PARTY_SEAT).addTag(CHAIR).addTag(STOOL);
		for (var wood : YSF_WOODS) {
			// ResourceLocation.parse, not GensokyoLegacy.loc: loc() namespaces a
			// bare path with our own modid, so "youkaisfeasts:x" would gain one.
			pvd.addTag(PARTY_TABLE).addOptional(new ResourceLocation("youkaisfeasts:" + wood + "_dining_table"));
			pvd.addTag(PARTY_SEAT).addOptional(new ResourceLocation("youkaisfeasts:" + wood + "_dining_chair"));
		}
	}

	/**
	 * The wood names {@code GLDecoBlocks.WoodType} covers, spelled out rather than read from it. <p> A tag provider
	 * runs while the registries are still being walked, and touching {@code GLDecoBlocks} from there class-initialises
	 * it, which registers blocks and mutates the provider list mid-iteration. Datagen does not fail loudly — it simply
	 * never returns. Keep this list in step with {@code WoodType} by hand.
	 */
	private static final String[] YSF_WOODS = {
			"oak", "birch", "spruce", "jungle", "dark_oak", "acacia",
			"crimson", "warped", "mangrove", "cherry", "bamboo"
	};

	public static void onItemTagGen(RegistrateItemTagsProvider pvd) {
		pvd.addTag(CURRENCY).add(GLItems.COIN.get(), Items.GOLD_INGOT);
		pvd.addTag(HUGE_MUSHROOM)
				.add(Items.MUSHROOM_STEM, Items.BROWN_MUSHROOM_BLOCK, Items.RED_MUSHROOM_BLOCK);
		pvd.addTag(COOKIE_FOOD).add(Items.COOKIE);
		pvd.addTag(COOKED_MEAT).add(Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN,
				Items.COOKED_MUTTON, Items.COOKED_RABBIT, Items.COOKED_COD, Items.COOKED_SALMON);
		// no mace on 1.20.1
		pvd.addTag(WRENCH_REPAIRABLE).add(Items.TRIDENT, Items.SHIELD, Items.FISHING_ROD);
		pvd.addTag(BACKPACK_UPGRADE).add(GLBackpacks.STACKING_UPGRADE.get(), GLBackpacks.FLUID_TANK.get(),
				GLBackpacks.FLUID_STACKING_UPGRADE.get(), GLBackpacks.DOLL_UPGRADE.get(),
				GLBackpacks.KAPPA_MAGNET.get(), GLBackpacks.IRON_DRAGONFLY.get(), GLBackpacks.AIR_TANK.get(),
				GLBackpacks.MECHANICAL_ARM.get());
		pvd.addTag(DOLL).add(GLItems.DOLL.get());
		pvd.addTag(BACKPACK).add(GLBackpacks.NITORI_BACKPACK.get().asItem(), GLBackpacks.KAPPA_BACKPACK.get().asItem());
		pvd.addTag(SEWING_THREAD).add(GLItems.MYSTICAL_THREAD.get(), Items.STRING);
		pvd.addTag(MYSTIA_FISHING_ROD_VALID).addTag(ItemTags.FISHES)
				.addOptional(ResourceLocation.fromNamespaceAndPath("youkaisfeasts", "crab"))
				.addOptional(ResourceLocation.fromNamespaceAndPath("youkaishomecoming", "crab"));
		pvd.addTag(ItemTags.FISHES).add(GLItems.LAMPREY.get());
		pvd.addTag(RAW_EEL).add(GLItems.LAMPREY.get());
		pvd.addTag(FORGE_RAW_EEL).add(GLItems.LAMPREY.get());
		pvd.addTag(DIET_PROTEINS).add(GLItems.LAMPREY.get());
		pvd.addTag(LAMPREY).add(GLItems.LAMPREY.get())
				.addOptional(ResourceLocation.fromNamespaceAndPath("youkaisfeasts", "raw_lamprey"))
				.addOptional(ResourceLocation.fromNamespaceAndPath("youkaishomecoming", "raw_lamprey"));
		addTiles(pvd, TILE_VARIANTS_ITEM);
		// the debug and spell-card items are tagged on the items themselves; everything else arrives by whole tags
		pvd.addTag(WEBSITE_HIDDEN).addTag(DEBUG_ITEMS).addTag(SPELL_CARD);
	}

	public static void onEntityTagGen(RegistrateTagsProvider.IntrinsicImpl<EntityType<?>> pvd) {
		pvd.addTag(FLESH_SOURCE).add(EntityType.EVOKER, EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.ILLUSIONER, EntityType.WITCH,
				EntityType.VILLAGER, EntityType.WANDERING_TRADER, EntityType.PLAYER);

		pvd.addTag(SKULL_SOURCE).add(EntityType.SKELETON, EntityType.STRAY);
		pvd.addTag(WITHER_SOURCE).add(EntityType.WITHER_SKELETON, EntityType.WITHER);
		pvd.addTag(ZOMBIE_SOURCE).add(EntityType.ZOMBIE, EntityType.ZOMBIE_VILLAGER, EntityType.HUSK, EntityType.DROWNED);
		pvd.addTag(ZOMBIES).add(EntityType.ZOMBIE, EntityType.ZOMBIE_VILLAGER, EntityType.HUSK, EntityType.DROWNED);
		pvd.addTag(CREEPER_SOURCE).add(EntityType.CREEPER);
		pvd.addTag(PIGLIN_SOURCE).add(EntityType.PIGLIN, EntityType.PIGLIN_BRUTE);

		pvd.addTag(YOUKAI_IGNORE).add(EntityType.ENDER_DRAGON);

		pvd.addTag(UMBRELLA_CAPTURE_BLACKLIST).addTag(Tags.EntityTypes.BOSSES).add(EntityType.WARDEN);
		pvd.addTag(FEEDABLE_FAIRIES).add(GLEntities.PLAIN_FAIRY.get(), GLEntities.CIRNO.get());
	}

	public static void onEffectTagGen(RegistrateTagsProvider.IntrinsicImpl<MobEffect> pvd) {
		pvd.addTag(L2TagGen.TRACKED_EFFECTS).add(GLEffects.STUN.get(), GLEffects.BAKA.get());
	}

	public static TagKey<Item> item(String id) {
		return ItemTags.create(GensokyoLegacy.loc(id));
	}

	public static TagKey<Block> block(String id) {
		return BlockTags.create(GensokyoLegacy.loc(id));
	}

	public static TagKey<EntityType<?>> entity(String id) {
		return TagKey.create(Registries.ENTITY_TYPE, GensokyoLegacy.loc(id));
	}

}
