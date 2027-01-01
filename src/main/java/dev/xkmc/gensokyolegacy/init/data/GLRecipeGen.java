package dev.xkmc.gensokyolegacy.init.data;

import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import com.tterrag.registrate.util.DataIngredient;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.recipe.UnorderedAlchemyRecipeBuilder;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.recipe.WitchEnhanceBuilder;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.recipe.WitchMergeBuilder;
import dev.xkmc.gensokyolegacy.content.block.functional.alchemypot.stage.PotionStageBuilder;
import dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe.*;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.content.item.hexbrew.HexBrew;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLDecoBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLNaturalBlocks;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public class GLRecipeGen {

	public static void genRecipe(RegistrateRecipeProvider pvd) {
		furniture(pvd);
		scrolls(pvd);
		hexbrew(pvd);
		fairyStuff(pvd);
		myouren(pvd);
		sewing(pvd);
		backpackUpgrades(pvd);

		// a coin stack is eight coins, packed and unpacked as a shapeless pile rather than a 3×3 block
		unlock(pvd, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, GLItems.COIN_STACK.get())::unlockedBy,
				GLItems.COIN.get())
				.requires(GLItems.COIN.get(), 8)
				.save(pvd);
		unlock(pvd, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, GLItems.COIN.get(), 8)::unlockedBy,
				GLItems.COIN_STACK.get())
				.requires(GLItems.COIN_STACK.get())
				.save(pvd);

		unlock(pvd, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, GLItems.INVITATION_LETTER.get(), 4)::unlockedBy, Items.PAPER)
				.requires(Items.PAPER).requires(Items.POPPY).save(pvd);
	}

	private static void fairyStuff(RegistrateRecipeProvider pvd) {
		// one cake stirred with one dust comes out as seven: the dust is the whole
		// reason a cake beats a cookie, and seven makes feeding her worth the trip
		unlock(pvd, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, GLItems.FAIRY_CAKE.get(), 7)::unlockedBy,
				GLItems.FAIRY_DUST.get())
				.requires(Items.CAKE)
				.requires(GLItems.FAIRY_DUST.get())
				.save(pvd, GensokyoLegacy.loc("fairy_cake_from_cake_and_dust"));

		// one crystal crushed down, the other way into the loop. Four, because it is the
		// only source not gated on standing in front of a fairy
		unlock(pvd, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, GLItems.FAIRY_DUST.get(), 4)::unlockedBy,
				GLItems.FAIRY_ICE_CRYSTAL.get())
				.requires(GLItems.FAIRY_ICE_CRYSTAL.get())
				.save(pvd, GensokyoLegacy.loc("fairy_dust_from_fairy_ice_crystal"));

		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, Blocks.BLUE_ICE, 8)::unlockedBy,
				GLItems.FAIRY_ICE_CRYSTAL.get())
				.pattern("III")
				.pattern("ICI")
				.pattern("III")
				.define('I', Items.ICE)
				.define('C', GLItems.FAIRY_ICE_CRYSTAL.get())
				.save(pvd, GensokyoLegacy.loc("blue_ice_from_ice_and_fairy_ice_crystal"));

		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, GLItems.ICE_WINGS.get())::unlockedBy,
				GLItems.FAIRY_ICE_CRYSTAL.get())
				.pattern("C C").pattern("CCC").pattern("C C")
				.define('C', GLItems.FAIRY_ICE_CRYSTAL.get()).save(pvd);

		// the dust spans the middle row and the membranes the four corners, which lays the same
		// seven pieces out as wings rather than as the plus sign they would otherwise be
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, GLItems.FAIRY_WINGS.get())::unlockedBy,
				GLItems.FAIRY_DUST.get())
				.pattern("P P").pattern("DDD").pattern("P P")
				.define('P', Items.PHANTOM_MEMBRANE).define('D', GLItems.FAIRY_DUST.get())
				.save(pvd);
	}

	public static void hexbrew(RegistrateRecipeProvider pvd) {

		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLBlocks.ALCHEMY_POT.get(), 1)::unlockedBy, Items.IRON_INGOT)
				.pattern("I I").pattern("IFI").pattern("III")
				.define('I', Items.IRON_INGOT).define('F', GLNaturalBlocks.STAR_FLOWER).save(pvd);

		// hexbrew
		{
			unlock(pvd, new UnorderedAlchemyRecipeBuilder()
					.fluid(Fluids.WATER)
					.add(GLNaturalBlocks.GHOST_FIRE_MUSHROOM_SET.cap.get())
					.add(GLNaturalBlocks.DREAM_MUSHROOM_SET.cap.get())
					.time(200)
					.resultFluid(HexBrew.MUNDANE_HEXBREW.getSource(), 1000)
					::unlockedBy, GLNaturalBlocks.GHOST_FIRE_MUSHROOM_SET.cap.get().asItem())
					.save(pvd, GensokyoLegacy.loc("mundane_hexbrew"));

			unlock(pvd, new UnorderedAlchemyRecipeBuilder()
					.fluid(HexBrew.MUNDANE_HEXBREW.getSource())
					.add(Items.BLAZE_POWDER)
					.add(Items.GUNPOWDER)
					.time(200)
					.resultFluid(HexBrew.EXPLOSIVE_HEXBREW.getSource(), 1000)
					::unlockedBy, Items.BLAZE_POWDER)
					.save(pvd, GensokyoLegacy.loc("explosive_hexbrew"));

			unlock(pvd, new UnorderedAlchemyRecipeBuilder()
					.fluid(HexBrew.MUNDANE_HEXBREW.getSource())
					.add(GLNaturalBlocks.DEMONIC_MIASMA_MUSHROOM_SET.cap.get())
					.add(Items.SPIDER_EYE)
					.add(Items.ROTTEN_FLESH)
					.add(Items.ROTTEN_FLESH)
					.add(Items.ROTTEN_FLESH)
					.add(Items.ROTTEN_FLESH)
					.time(400)
					.resultFluid(HexBrew.MIASMA_HEXBREW.getSource(), 1000)
					::unlockedBy, GLNaturalBlocks.DEMONIC_MIASMA_MUSHROOM_SET.cap.get().asItem())
					.save(pvd, GensokyoLegacy.loc("miasma_hexbrew"));

			// the fairy brew: same carrier as all the others, spiked with
			// the fairy's own powder; drunk rather than thrown, so it grants Floating.
			unlock(pvd, new UnorderedAlchemyRecipeBuilder()
					.fluid(HexBrew.MUNDANE_HEXBREW.getSource())
					.add(GLItems.FAIRY_DUST.get())
					.add(GLNaturalBlocks.DREAM_MUSHROOM_SET.cap.get())
					.add(GLNaturalBlocks.DREAM_MUSHROOM_SET.cap.get())
					.add(GLNaturalBlocks.STAR_FLOWER)
					.time(400)
					.resultFluid(HexBrew.FAIRY_HEXBREW.getSource(), 1000)
					::unlockedBy, GLItems.FAIRY_DUST.get())
					.save(pvd, GensokyoLegacy.loc("fairy_hexbrew"));
		}

		// the elixir is a carrier, not a brew of its own: a full tank of it plus
		// the one ingredient that decides which of the three comes out
		{
			unlock(pvd, new UnorderedAlchemyRecipeBuilder()
					.fluid(HexBrew.HEXBREW_ELIXIR.getSource())
					.add(Items.SHULKER_SHELL)
					.time(400)
					.resultFluid(HexBrew.SHIELD_HEXBREW.getSource(), 1000)
					::unlockedBy, Items.SHULKER_SHELL)
					.save(pvd, GensokyoLegacy.loc("shield_hexbrew"));

			unlock(pvd, new UnorderedAlchemyRecipeBuilder()
					.fluid(HexBrew.HEXBREW_ELIXIR.getSource())
					.add(GLNaturalBlocks.STAR_FLOWER).add(GLNaturalBlocks.STAR_FLOWER)
					.add(GLNaturalBlocks.STAR_FLOWER).add(GLNaturalBlocks.STAR_FLOWER)
					.time(400)
					.resultFluid(HexBrew.STARLIGHT_HEXBREW.getSource(), 1000)
					::unlockedBy, GLNaturalBlocks.STAR_FLOWER.asItem())
					.save(pvd, GensokyoLegacy.loc("starlight_hexbrew"));

			var miasmaCap = GLNaturalBlocks.DEMONIC_MIASMA_MUSHROOM_SET.cap.get();
			unlock(pvd, new UnorderedAlchemyRecipeBuilder()
					.fluid(HexBrew.HEXBREW_ELIXIR.getSource())
					.add(miasmaCap).add(miasmaCap).add(miasmaCap).add(miasmaCap)
					.time(400)
					.resultFluid(HexBrew.HYPHAE_HEXBREW.getSource(), 1000)
					::unlockedBy, miasmaCap.asItem())
					.save(pvd, GensokyoLegacy.loc("hyphae_hexbrew"));
		}

		// the refined hexbrews: the solvent brews overclocked by re-brewing them on the
		// elixir, same ingredients and yield, the charge buying one more level of the thing.
		{
			unlock(pvd, new UnorderedAlchemyRecipeBuilder()
					.fluid(HexBrew.HEXBREW_ELIXIR.getSource())
					.add(Items.BLAZE_POWDER)
					.add(Items.GUNPOWDER)
					.time(200)
					.resultFluid(HexBrew.REFINED_EXPLOSIVE_HEXBREW.getSource(), 1000)
					::unlockedBy, Items.BLAZE_POWDER)
					.save(pvd, GensokyoLegacy.loc("refined_explosive_hexbrew"));

			unlock(pvd, new UnorderedAlchemyRecipeBuilder()
					.fluid(HexBrew.HEXBREW_ELIXIR.getSource())
					.add(GLNaturalBlocks.DEMONIC_MIASMA_MUSHROOM_SET.cap.get())
					.add(Items.SPIDER_EYE)
					.add(Items.ROTTEN_FLESH)
					.add(Items.ROTTEN_FLESH)
					.add(Items.ROTTEN_FLESH)
					.add(Items.ROTTEN_FLESH)
					.time(400)
					.resultFluid(HexBrew.REFINED_MIASMA_HEXBREW.getSource(), 1000)
					::unlockedBy, GLNaturalBlocks.DEMONIC_MIASMA_MUSHROOM_SET.cap.get().asItem())
					.save(pvd, GensokyoLegacy.loc("refined_miasma_hexbrew"));

			unlock(pvd, new UnorderedAlchemyRecipeBuilder()
					.fluid(HexBrew.HEXBREW_ELIXIR.getSource())
					.add(GLItems.FAIRY_DUST.get())
					.add(GLNaturalBlocks.DREAM_MUSHROOM_SET.cap.get())
					.add(GLNaturalBlocks.DREAM_MUSHROOM_SET.cap.get())
					.add(GLNaturalBlocks.STAR_FLOWER)
					.time(400)
					.resultFluid(HexBrew.REFINED_FAIRY_HEXBREW.getSource(), 1000)
					::unlockedBy, GLItems.FAIRY_DUST.get())
					.save(pvd, GensokyoLegacy.loc("refined_fairy_hexbrew"));
		}

		// potion
		{
			unlock(pvd, new PotionStageBuilder(GensokyoLegacy.loc("potion_stage"))::unlockedBy, Items.POTION).save(pvd);

			unlock(pvd, new WitchMergeBuilder(GensokyoLegacy.loc("witch_hexbrew_1"), Items.POTION, 1)
					.fluid(HexBrew.MUNDANE_HEXBREW.getSource())
					.add(GLNaturalBlocks.FLAME_CATTAIL)
					.add(GLNaturalBlocks.GHOST_FIRE_MUSHROOM_SET.cap)
					.time(200)
					.resultFluid(HexBrew.WITCH_HEXBREW.getSource(), 250)
					::unlockedBy, GLNaturalBlocks.FLAME_CATTAIL.asItem())
					.save(pvd);

			unlock(pvd, new WitchMergeBuilder(GensokyoLegacy.loc("witch_splash_1"), Items.SPLASH_POTION, 1)
					.fluid(HexBrew.MUNDANE_HEXBREW.getSource())
					.add(GLNaturalBlocks.FLAME_CATTAIL)
					.add(GLNaturalBlocks.GHOST_FIRE_MUSHROOM_SET.cap)
					.add(Items.GUNPOWDER)
					.time(200)
					.resultFluid(HexBrew.WITCH_SPLASH.getSource(), 250)
					::unlockedBy, GLNaturalBlocks.FLAME_CATTAIL.asItem())
					.save(pvd);

			unlock(pvd, new WitchMergeBuilder(GensokyoLegacy.loc("witch_hexbrew_2"), Items.POTION, 2)
					.fluid(HexBrew.MUNDANE_HEXBREW.getSource())
					.add(GLNaturalBlocks.FLAME_CATTAIL)
					.add(GLNaturalBlocks.STAR_FLOWER)
					.time(200)
					.resultFluid(HexBrew.WITCH_HEXBREW.getSource(), 250)
					::unlockedBy, GLNaturalBlocks.STAR_FLOWER.asItem())
					.save(pvd);

			unlock(pvd, new WitchMergeBuilder(GensokyoLegacy.loc("witch_splash_2"), Items.SPLASH_POTION, 2)
					.fluid(HexBrew.MUNDANE_HEXBREW.getSource())
					.add(GLNaturalBlocks.FLAME_CATTAIL)
					.add(GLNaturalBlocks.STAR_FLOWER)
					.add(Items.GUNPOWDER)
					.time(200)
					.resultFluid(HexBrew.WITCH_SPLASH.getSource(), 250)
					::unlockedBy, GLNaturalBlocks.FLAME_CATTAIL.asItem())
					.save(pvd);

			unlock(pvd, new WitchMergeBuilder(GensokyoLegacy.loc("witch_hexbrew_3"), Items.POTION, 3)
					.fluid(HexBrew.MUNDANE_HEXBREW.getSource())
					.add(GLNaturalBlocks.FLAME_CATTAIL)
					.add(Items.DRAGON_BREATH)
					.time(200)
					.resultFluid(HexBrew.WITCH_HEXBREW.getSource(), 250)
					::unlockedBy, Items.DRAGON_BREATH)
					.save(pvd);

			unlock(pvd, new WitchMergeBuilder(GensokyoLegacy.loc("witch_splash_3"), Items.SPLASH_POTION, 3)
					.fluid(HexBrew.MUNDANE_HEXBREW.getSource())
					.add(GLNaturalBlocks.FLAME_CATTAIL)
					.add(Items.DRAGON_BREATH)
					.add(Items.GUNPOWDER)
					.time(200)
					.resultFluid(HexBrew.WITCH_SPLASH.getSource(), 250)
					::unlockedBy, GLNaturalBlocks.FLAME_CATTAIL.asItem())
					.save(pvd);

			unlock(pvd, new WitchEnhanceBuilder(GensokyoLegacy.loc("witch_hexbrew_enhance"))
					.fluid(HexBrew.WITCH_HEXBREW.getSource())
					.add(GLNaturalBlocks.FLAME_CATTAIL)
					.add(Items.BLAZE_POWDER)
					.add(Items.REDSTONE)
					.time(200)
					.resultFluid(HexBrew.WITCH_HEXBREW.getSource(), 250)
					::unlockedBy, Items.BLAZE_POWDER)
					.save(pvd);

			unlock(pvd, new WitchEnhanceBuilder(GensokyoLegacy.loc("witch_splash_enhance"))
					.fluid(HexBrew.WITCH_SPLASH.getSource())
					.add(GLNaturalBlocks.FLAME_CATTAIL)
					.add(Items.BLAZE_POWDER)
					.add(Items.REDSTONE)
					.time(200)
					.resultFluid(HexBrew.WITCH_SPLASH.getSource(), 250)
					::unlockedBy, Items.BLAZE_POWDER)
					.save(pvd);

			unlock(pvd, new UnorderedAlchemyRecipeBuilder()
					.fluid(HexBrew.WITCH_HEXBREW.getSource())
					.add(Items.GUNPOWDER)
					.time(200)
					.resultFluid(HexBrew.WITCH_SPLASH.getSource(), 1000)
					::unlockedBy, Items.GUNPOWDER)
					.save(pvd, GensokyoLegacy.loc("witch_splash_from_hexbrew"));
		}

	}

	public static <T> T unlock(RegistrateRecipeProvider pvd, BiFunction<String, Criterion<InventoryChangeTrigger.TriggerInstance>, T> func, Item item) {
		return func.apply("has_" + pvd.safeName(item), DataIngredient.items(item).getCriterion(pvd));
	}

	private static void dyeItem(RegistrateRecipeProvider pvd, Item from, DyeColor dye, ItemLike to, String name) {
		unlock(pvd, ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, to)::unlockedBy, from)
				.requires(from)
				.requires(dye.getTag())
				.save(pvd, GensokyoLegacy.loc(name));
		unlock(pvd, ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, to, 8)::unlockedBy, from)
				.requires(from, 8)
				.requires(dye.getTag())
				.save(pvd, GensokyoLegacy.loc(name + "_bulk"));
	}

	private static void furniture(RegistrateRecipeProvider pvd) {
		for (var e : GLDecoBlocks.WoodType.values()) {
			var plank = DataIngredient.items(e.plank);
			pvd.stonecutting(plank, RecipeCategory.DECORATIONS, e.stool);
			pvd.stonecutting(plank, RecipeCategory.DECORATIONS, e.largeTable);
			pvd.stonecutting(plank, RecipeCategory.DECORATIONS, e.largeChair);
			pvd.stonecutting(plank, RecipeCategory.BUILDING_BLOCKS, e.wall, 2);
			pvd.stonecutting(plank, RecipeCategory.BUILDING_BLOCKS, e.door);
		}

		// cushion: wool stuffed with string (3 wool at 100 + string = 300 fuel into 6 = 50 each)
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLDecoBlocks.CUSHION.get(), 6)::unlockedBy, Items.STRING)
				.pattern("S S").pattern("WWW")
				.define('W', Blocks.WHITE_WOOL).define('S', Items.STRING).save(pvd);

		// tiles are glazed the way vanilla stains terracotta: 8 deepslate tiles around a dye
		for (int i = 0; i < GLDecoBlocks.TILE_COLORS.length; i++) {
			var dye = DyeItem.byColor(GLDecoBlocks.TILE_COLORS[i]);
			unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS,
					GLDecoBlocks.TILE_SETS[i].block.get(), 8)::unlockedBy, dye)
					.pattern("###").pattern("#X#").pattern("###")
					.define('#', Blocks.DEEPSLATE_TILES).define('X', dye)
					.save(pvd);
		}

		// tatami block: bound straw (hay and string are not fuel, so no burn time).
		// one block cuts into 8 thin mats, or 3 blocks craft into 16
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, GLDecoBlocks.TATAMI_BLOCK.get(), 4)::unlockedBy, Items.STRING)
				.pattern("SHS").pattern("HHH").pattern("SHS")
				.define('H', Blocks.HAY_BLOCK).define('S', Items.STRING).save(pvd);
		pvd.stonecutting(DataIngredient.items(GLDecoBlocks.TATAMI_BLOCK.get()),
				RecipeCategory.BUILDING_BLOCKS, GLDecoBlocks.TATAMI, 8);
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, GLDecoBlocks.TATAMI.get(), 16)::unlockedBy,
				GLDecoBlocks.TATAMI_BLOCK.get().asItem())
				.pattern("TTT")
				.define('T', GLDecoBlocks.TATAMI_BLOCK.get()).save(pvd);

		// paper windows: paper panes in a stick frame, shoji uses a full stick lattice.
		// 4 sticks at 100 burn time into 4 windows = 100 each, cut panes quarter it
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, GLDecoBlocks.GLASS.get(), 4)::unlockedBy, Items.PAPER)
				.pattern("SPS").pattern("PPP").pattern("SPS")
				.define('S', Items.STICK).define('P', Items.PAPER).save(pvd);
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, GLDecoBlocks.SHOJI_FRAME.get(), 4)::unlockedBy, Items.PAPER)
				.pattern("SSS").pattern("SPS").pattern("SSS")
				.define('S', Items.STICK).define('P', Items.PAPER).save(pvd);
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, GLDecoBlocks.GLASS_PANE.get(), 16)::unlockedBy, GLDecoBlocks.GLASS.get().asItem())
				.pattern("PPP").pattern("PPP")
				.define('P', GLDecoBlocks.GLASS.get()).save(pvd);
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, GLDecoBlocks.SHOJI_FRAME_PANE.get(), 16)::unlockedBy, GLDecoBlocks.SHOJI_FRAME.get().asItem())
				.pattern("PPP").pattern("PPP")
				.define('P', GLDecoBlocks.SHOJI_FRAME.get()).save(pvd);
		pvd.stonecutting(DataIngredient.items(GLDecoBlocks.GLASS.get()),
				RecipeCategory.BUILDING_BLOCKS, GLDecoBlocks.GLASS_PANE, 4);
		pvd.stonecutting(DataIngredient.items(GLDecoBlocks.SHOJI_FRAME.get()),
				RecipeCategory.BUILDING_BLOCKS, GLDecoBlocks.SHOJI_FRAME_PANE, 4);

		// a plate is a glazed terracotta cut thin, 16 to a block; terracotta is not fuel
		pvd.stonecutting(DataIngredient.items(Blocks.WHITE_GLAZED_TERRACOTTA),
				RecipeCategory.DECORATIONS, GLBlocks.PLATE, 16);

		// grill: iron bars over a stone brick body
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLBlocks.GRILL.get())::unlockedBy, Items.IRON_BARS)
				.pattern("III")
				.pattern("SSS")
				.pattern("SSS")
				.define('I', Items.IRON_BARS)
				.define('S', Blocks.STONE_BRICKS).save(pvd);

		// paper sliding door: shoji lattice door, paper in a stick grid like shoji frame
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, GLDecoBlocks.PAPER_SLIDING_DOOR.get())::unlockedBy, Items.PAPER)
				.pattern("SPS").pattern("PSP").pattern("SPS")
				.define('S', Items.STICK).define('P', Items.PAPER).save(pvd);

		// case goods are cut from dark oak logs on the stonecutter (1 log at 300
		// burn time into 1 piece, so fuel stays 300)
		var darkOakLog = DataIngredient.items(Blocks.DARK_OAK_LOG);
		// drawer cabinet: chest core with stick runners
		pvd.stonecutting(darkOakLog, RecipeCategory.DECORATIONS, GLFurniture.DRAWER_CABINET);
		// door cabinet: full plank carcass
		pvd.stonecutting(darkOakLog, RecipeCategory.DECORATIONS, GLFurniture.DOOR_CABINET);
		// birch shelf
		pvd.stonecutting(darkOakLog, RecipeCategory.DECORATIONS, GLFurniture.SHELF);
		// tea table with glass top
		pvd.stonecutting(darkOakLog, RecipeCategory.DECORATIONS, GLFurniture.TEA_TABLE);
		// lending shelf for player books
		pvd.stonecutting(darkOakLog, RecipeCategory.DECORATIONS, GLFurniture.BOOK_SHELF);
		// crate: slatted box cut from dark oak planks
		pvd.stonecutting(DataIngredient.items(Blocks.DARK_OAK_PLANKS),
				RecipeCategory.DECORATIONS, GLFurniture.CRATE);
		// base carton: folded paper (dyed cartons are shapeless dyeing in GLFurniture)
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLFurniture.CARTON.get(), 2)::unlockedBy, Items.PAPER)
				.pattern("PPP").pattern("PPP")
				.define('P', Items.PAPER).save(pvd);

		unlock(pvd, ShapedRecipeBuilder.shaped(
				RecipeCategory.DECORATIONS, GLDecoBlocks.WROUGHT_IRON_BARS.get(), 8)::unlockedBy, Items.IRON_BARS)
				.pattern("I I").pattern("IBI").pattern("I I")
				.define('I', Items.IRON_BARS).define('B', Items.BLACK_DYE).save(pvd);
		// two bars stacked, like a vanilla pillar
		unlock(pvd, ShapedRecipeBuilder.shaped(
						RecipeCategory.DECORATIONS, GLDecoBlocks.WROUGHT_IRON_PILLAR.get())::unlockedBy,
				GLDecoBlocks.WROUGHT_IRON_BARS.get().asItem())
				.pattern("W").pattern("W")
				.define('W', GLDecoBlocks.WROUGHT_IRON_BARS.get()).save(pvd);
		// a bar laid flat as the stand, three candles on top: the block burns
		// three wicks, so the candles are consumed instead of placed
		unlock(pvd, ShapedRecipeBuilder.shaped(
						RecipeCategory.DECORATIONS, GLFurniture.CANDLESTICK.get())::unlockedBy,
				GLDecoBlocks.WROUGHT_IRON_BARS.get().asItem())
				.pattern("CCC").pattern(" W ")
				.define('W', GLDecoBlocks.WROUGHT_IRON_BARS.get()).define('C', Items.CANDLE).save(pvd);

		// magic table: two large dark oak tables with a red carpet top stretched over them
		var largeTable = GLDecoBlocks.WoodType.DARK_OAK.largeTable.get();
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLFurniture.MAGIC_TABLE.get())::unlockedBy,
				largeTable.asItem())
				.pattern("CC").pattern("TT")
				.define('T', largeTable).define('C', Items.RED_CARPET).save(pvd);

		// paper lantern: a paper window wrapped around a torch
		unlock(pvd, ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, GLFurniture.PAPER_LANTERN.get())::unlockedBy,
				GLDecoBlocks.GLASS.get().asItem())
				.requires(GLDecoBlocks.GLASS.get())
				.requires(Items.TORCH)
				.save(pvd);

		// the coloured lanterns are one paper lantern dyed, in singles and in eights
		dyeItem(pvd, GLFurniture.PAPER_LANTERN.get().asItem(), DyeColor.WHITE,
				GLFurniture.WHITE_LANTERN.get(), "white_lantern");
		dyeItem(pvd, GLFurniture.PAPER_LANTERN.get().asItem(), DyeColor.RED,
				GLFurniture.RED_LANTERN.get(), "red_lantern");
		dyeItem(pvd, GLFurniture.PAPER_LANTERN.get().asItem(), DyeColor.GREEN,
				GLFurniture.GREEN_FRAME_LANTERN.get(), "green_frame_lantern");
		dyeItem(pvd, GLFurniture.WHITE_LANTERN.get().asItem(), DyeColor.BLACK,
				GLFurniture.LETTERED_WHITE_LANTERN.get(), "lettered_white_lantern");
		dyeItem(pvd, GLFurniture.RED_LANTERN.get().asItem(), DyeColor.BLACK,
				GLFurniture.LETTERED_RED_LANTERN.get(), "lettered_red_lantern");

		// flagpole: a plain fence post
		pvd.stonecutting(DataIngredient.items(Blocks.OAK_FENCE),
				RecipeCategory.DECORATIONS, GLFurniture.FLAGPOLE);

		// censer: an iron ingot cut into a burner
		pvd.stonecutting(DataIngredient.items(Items.IRON_INGOT),
				RecipeCategory.DECORATIONS, GLFurniture.CENSER);
	}

	private static void scrolls(RegistrateRecipeProvider pvd) {
		var empty = GLDecoBlocks.SCROLL_EMPTY.get().asItem();

		// empty scroll: paper between a stick roller at each end and straw ties at the sides
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, empty)::unlockedBy, Items.PAPER)
				.pattern("PSP").pattern("MPM").pattern("PSP")
				.define('P', Items.PAPER).define('S', Items.STICK)
				.define('M', GLItems.MYSTICAL_STRAW).save(pvd);

		// scroll pile: two empty scrolls stacked
		unlock(pvd, ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, GLDecoBlocks.SCROLL_PILE.get())::unlockedBy, empty)
				.requires(empty, 2).save(pvd);

		dyeItem(pvd, GLDecoBlocks.SCROLL_PILE.get().asItem(), DyeColor.GREEN,
				GLDecoBlocks.GREEN_SCROLL_PILE.get(), "green_scroll_pile");

		// the written scrolls are an empty scroll with dyed ties: top and bottom marks
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLDecoBlocks.SCROLL_CLOUD.get())::unlockedBy, empty)
				.pattern("G").pattern("S")
				.define('G', Items.GRAY_DYE).define('S', empty).save(pvd);
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLDecoBlocks.SCROLL_BISHAMONTEN.get())::unlockedBy, empty)
				.pattern("K").pattern("S")
				.define('K', Items.BLACK_DYE).define('S', empty).save(pvd);
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLDecoBlocks.SCROLL_SUN.get())::unlockedBy, empty)
				.pattern("R").pattern("S").pattern("G")
				.define('R', Items.RED_DYE).define('S', empty).define('G', Items.GRAY_DYE).save(pvd);
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLDecoBlocks.SCROLL_TEMPLE.get())::unlockedBy, empty)
				.pattern("G").pattern("S").pattern("G")
				.define('G', Items.GRAY_DYE).define('S', empty).save(pvd);
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLDecoBlocks.SCROLL_TEXT.get())::unlockedBy, empty)
				.pattern("G").pattern("S").pattern("K")
				.define('G', Items.GRAY_DYE).define('S', empty).define('K', Items.BLACK_DYE).save(pvd);
	}

	private static void sewing(RegistrateRecipeProvider pvd) {
		// machine: five iron ingots in an upside-down T with a mystical thread at the top left
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLFurniture.SEWING_MACHINE.get())::unlockedBy,
				Items.IRON_INGOT)
				.pattern("TI ").pattern(" I ").pattern("III")
				.define('T', GLItems.MYSTICAL_THREAD.get()).define('I', Items.IRON_INGOT)
				.save(pvd);

		// doll repair: a damaged doll, a mystical straw and white wool, one thread per quarter missing
		unlock(pvd, new DollRepairRecipeBuilder(GLItems.DOLL.get(), 1)::unlockedBy, GLItems.DOLL.get())
				.requires(GLTagGen.DOLL)
				.requires(GLItems.MYSTICAL_STRAW.get())
				.requires(Blocks.WHITE_WOOL)
				.thread(GLItems.MYSTICAL_THREAD.get(), 1)
				.save(pvd, GensokyoLegacy.loc("doll_repair"));

		// doll: four wool around a mystical straw, sewn from an existing doll as the sample; the
		// top wool decides the doll's colour, and one hexbrew elixir is sewn in
		unlock(pvd, new DollSewingRecipeBuilder(GLItems.DOLL.get(), 1)::unlockedBy, GLItems.DOLL.get())
				.pattern(" W ", "WSW", " W ")
				.define('W', ItemTags.WOOL)
				.define('S', GLItems.MYSTICAL_STRAW.get())
				.prototype(GLTagGen.DOLL)
				.thread(GLItems.MYSTICAL_THREAD.get(), 8)
				.hexbrew(HexBrew.HEXBREW_ELIXIR.bottle.get())
				.save(pvd, GensokyoLegacy.loc("doll"));

		// teddy bear: brown and white wool stuffed with string
		unlock(pvd, new ShapelessSewingRecipeBuilder(GLDecoBlocks.STURDY_TEDDY_BEAR.get(), 1)::unlockedBy,
				GLDecoBlocks.STURDY_TEDDY_BEAR.get().asItem())
				.requires(Blocks.BROWN_WOOL)
				.requires(Blocks.WHITE_WOOL)
				.prototype(GLDecoBlocks.STURDY_TEDDY_BEAR.get().asItem())
				.thread(Items.STRING, 2)
				.save(pvd, GensokyoLegacy.loc("sturdy_teddy_bear"));

		// kappa backpack: a chest sewn into four wool, from a backpack sample
		unlock(pvd, new ShapedSewingRecipeBuilder(GLBackpacks.KAPPA_BACKPACK.get(), 1)::unlockedBy,
				Items.CHEST)
				.pattern(" W ", "WCW", " W ")
				.define('W', ItemTags.WOOL)
				.define('C', Blocks.CHEST)
				.prototype(GLTagGen.BACKPACK)
				.thread(GLItems.MYSTICAL_THREAD.get(), 3)
				.save(pvd, GensokyoLegacy.loc("kappa_backpack"));

		// backpack copy: the same backpack duplicated through the gap portal, keeping its id and name
		unlock(pvd, new BackpackCopyRecipeBuilder(GLBackpacks.KAPPA_BACKPACK.get(), 1)::unlockedBy,
				GLBlocks.GAP_PORTAL.get().asItem())
				.pattern(" W ", "WGW", " W ")
				.define('W', ItemTags.WOOL)
				.define('G', GLBlocks.GAP_PORTAL.get())
				.prototype(GLTagGen.BACKPACK)
				.thread(GLItems.MYSTICAL_THREAD.get(), 3)
				.save(pvd, GensokyoLegacy.loc("backpack_copy"));

		// umbrella upgrades: add one unlock component to the umbrella with the mode's item, one thread
		unlock(pvd, new ComponentUpgradeRecipeBuilder(GLItems.BORDER_UMBRELLA.get(),
						DataComponentPatch.builder().set(GLItems.UMBRELLA_TRAVEL_UNLOCK.get(), true).build())::unlockedBy,
				GLItems.BORDER_UMBRELLA.get())
				.requires(Items.CHORUS_FRUIT)
				.thread(GLItems.MYSTICAL_THREAD.get(), 1)
				.save(pvd, GensokyoLegacy.loc("umbrella_travel"));
		unlock(pvd, new ComponentUpgradeRecipeBuilder(GLItems.BORDER_UMBRELLA.get(),
						DataComponentPatch.builder().set(GLItems.UMBRELLA_CAPTURE_UNLOCK.get(), true).build())::unlockedBy,
				GLItems.BORDER_UMBRELLA.get())
				.requires(Items.ECHO_SHARD)
				.thread(GLItems.MYSTICAL_THREAD.get(), 1)
				.save(pvd, GensokyoLegacy.loc("umbrella_capture"));

		// leather armor: vanilla leather patterns, sewn with mystical thread and a shield hexbrew
		var protection = pvd.resolve(Enchantments.PROTECTION);
		UnaryOperator<ItemStack> enchanted = stack -> {
			stack.enchant(protection, 4);
			return stack;
		};
		unlock(pvd, new ShapedSewingRecipeBuilder(Items.LEATHER_HELMET, 1)::unlockedBy, Items.LEATHER)
				.pattern("LLL", "L L")
				.define('L', Items.LEATHER)
				.thread(GLItems.MYSTICAL_THREAD.get(), 4)
				.hexbrew(HexBrew.SHIELD_HEXBREW.bottle.get())
				.result(enchanted)
				.save(pvd, GensokyoLegacy.loc("leather_armor_helmet"));
		unlock(pvd, new ShapedSewingRecipeBuilder(Items.LEATHER_CHESTPLATE, 1)::unlockedBy, Items.LEATHER)
				.pattern("L L", "LLL", "LLL")
				.define('L', Items.LEATHER)
				.thread(GLItems.MYSTICAL_THREAD.get(), 4)
				.hexbrew(HexBrew.SHIELD_HEXBREW.bottle.get())
				.result(enchanted)
				.save(pvd, GensokyoLegacy.loc("leather_armor_chestplate"));
		unlock(pvd, new ShapedSewingRecipeBuilder(Items.LEATHER_LEGGINGS, 1)::unlockedBy, Items.LEATHER)
				.pattern("LLL", "L L", "L L")
				.define('L', Items.LEATHER)
				.thread(GLItems.MYSTICAL_THREAD.get(), 4)
				.hexbrew(HexBrew.SHIELD_HEXBREW.bottle.get())
				.result(enchanted)
				.save(pvd, GensokyoLegacy.loc("leather_armor_leggings"));
		unlock(pvd, new ShapedSewingRecipeBuilder(Items.LEATHER_BOOTS, 1)::unlockedBy, Items.LEATHER)
				.pattern("L L", "L L")
				.define('L', Items.LEATHER)
				.thread(GLItems.MYSTICAL_THREAD.get(), 4)
				.hexbrew(HexBrew.SHIELD_HEXBREW.bottle.get())
				.result(enchanted)
				.save(pvd, GensokyoLegacy.loc("leather_armor_boots"));
	}

	private static void backpackUpgrades(RegistrateRecipeProvider pvd) {
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, GLBackpacks.STACKING_UPGRADE.get())::unlockedBy,
				GLBackpacks.EMPTY_UPGRADE.get())
				.pattern("XYX").pattern("XEX").pattern("XYX")
				.define('E', GLBackpacks.EMPTY_UPGRADE.get())
				.define('X', Items.IRON_INGOT)
				.define('Y', Items.ENDER_PEARL)
				.save(pvd, GensokyoLegacy.loc("stacking_upgrade"));
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, GLBackpacks.FLUID_TANK.get())::unlockedBy,
				GLBackpacks.EMPTY_UPGRADE.get())
				.pattern("RBR").pattern("GEG").pattern("RXR")
				.define('E', GLBackpacks.EMPTY_UPGRADE.get())
				.define('B', Items.BUCKET)
				.define('G', Items.GLASS)
				.define('X', Items.COPPER_BLOCK)
				.define('R', Items.REDSTONE)
				.save(pvd, GensokyoLegacy.loc("fluid_tank"));
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, GLBackpacks.FLUID_STACKING_UPGRADE.get())::unlockedBy,
				GLBackpacks.EMPTY_UPGRADE.get())
				.pattern("XYX").pattern("XEX").pattern("XYX")
				.define('E', GLBackpacks.EMPTY_UPGRADE.get())
				.define('X', Items.COPPER_INGOT)
				.define('Y', Items.ENDER_PEARL)
				.save(pvd, GensokyoLegacy.loc("fluid_stacking_upgrade"));
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, GLBackpacks.DOLL_UPGRADE.get())::unlockedBy,
				GLBackpacks.EMPTY_UPGRADE.get())
				.pattern("XYX").pattern("XEX").pattern("XYX")
				.define('E', GLBackpacks.EMPTY_UPGRADE.get())
				.define('X', GLItems.MYSTICAL_THREAD)
				.define('Y', Items.ENDER_PEARL)
				.save(pvd, GensokyoLegacy.loc("doll_upgrade"));
		unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, GLBackpacks.KAPPA_MAGNET.get())::unlockedBy,
				GLBackpacks.EMPTY_UPGRADE.get())
				.pattern("R R").pattern("XEX").pattern(" X ")
				.define('E', GLBackpacks.EMPTY_UPGRADE.get())
				.define('R', Items.REDSTONE)
				.define('X', Items.IRON_INGOT)
				.save(pvd, GensokyoLegacy.loc("kappa_magnet"));
	}

	private static void myouren(RegistrateRecipeProvider pvd) {
		GLRecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLFurniture.GRAVESTONE)::unlockedBy, Items.STONE)
				.pattern(" A ").pattern(" A ").pattern("BCB")
				.define('A', Items.STONE)
				.define('B', Items.STONE_SLAB)
				.define('C', Items.SOUL_SOIL)
				.save(pvd);

		GLRecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLFurniture.JIZO)::unlockedBy, Items.STONE)
				.pattern("A").pattern("B").pattern("C")
				.define('A', Items.CHISELED_STONE_BRICKS)
				.define('B', GLDecoBlocks.MYOUREN_BRICK_SET.block.get())
				.define('C', Items.POLISHED_DEEPSLATE_SLAB)
				.save(pvd);

		GLRecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLFurniture.JIZO_STRAW_HAT)::unlockedBy, Items.STONE)
				.pattern("A").pattern("B")
				.define('A', GLItems.MYSTICAL_STRAW)
				.define('B', GLFurniture.JIZO)
				.save(pvd);

		GLRecipeGen.unlock(pvd, ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GLFurniture.JIZO_MYOUREN)::unlockedBy, Items.STONE)
				.pattern("A").pattern("B")
				.define('A', Items.RED_WOOL)
				.define('B', GLFurniture.JIZO)
				.save(pvd);

		GLRecipeGen.unlock(pvd, ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, GLFurniture.MYOUREN_FLAG.get())::unlockedBy,
						GLFurniture.FLAGPOLE.get().asItem())
				.requires(Blocks.RED_WOOL)
				.requires(GLFurniture.FLAGPOLE.get())
				.save(pvd);

		pvd.stonecutting(DataIngredient.items(GLNaturalBlocks.STRIPPED_LOCUST_WOOD.get()),
				RecipeCategory.DECORATIONS, GLDecoBlocks.LOCUST_PLAQUE);

	}

	/**
	 * Noren: a curtain is its own colour of wool cut on the stonecutter, so the whole family has a vanilla entry point.
	 * Dyeing between the four patterns is added separately, next to each block's registration.
	 */
	public static void cutWool(RegistrateRecipeProvider pvd, DyeColor color, Supplier<? extends ItemLike> result) {
		pvd.stonecutting(DataIngredient.items(wool(color)), RecipeCategory.DECORATIONS, result);
	}

	/**
	 * {@link DyeColor} carries no reference to its wool block, so spell them out.
	 */
	private static Block wool(DyeColor color) {
		return switch (color) {
			case WHITE -> Blocks.WHITE_WOOL;
			case ORANGE -> Blocks.ORANGE_WOOL;
			case MAGENTA -> Blocks.MAGENTA_WOOL;
			case LIGHT_BLUE -> Blocks.LIGHT_BLUE_WOOL;
			case YELLOW -> Blocks.YELLOW_WOOL;
			case LIME -> Blocks.LIME_WOOL;
			case PINK -> Blocks.PINK_WOOL;
			case GRAY -> Blocks.GRAY_WOOL;
			case LIGHT_GRAY -> Blocks.LIGHT_GRAY_WOOL;
			case CYAN -> Blocks.CYAN_WOOL;
			case PURPLE -> Blocks.PURPLE_WOOL;
			case BLUE -> Blocks.BLUE_WOOL;
			case BROWN -> Blocks.BROWN_WOOL;
			case GREEN -> Blocks.GREEN_WOOL;
			case RED -> Blocks.RED_WOOL;
			case BLACK -> Blocks.BLACK_WOOL;
		};
	}

}
