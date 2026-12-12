package dev.xkmc.gensokyolegacy.init.data.biome.biomes;

import dev.xkmc.gensokyolegacy.content.block.nature.GoldenLotusBlock;
import dev.xkmc.gensokyolegacy.content.worldgen.feature.TreeFeatures.TreeType;
import dev.xkmc.gensokyolegacy.content.worldgen.feature.lake.LakeConfig;
import dev.xkmc.gensokyolegacy.content.worldgen.feature.template.TemplateFeatureConfig;
import dev.xkmc.gensokyolegacy.content.worldgen.placement.AvoidStructuresFilter;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.biome.AbstractBiomeGen;
import dev.xkmc.gensokyolegacy.init.data.biome.GensokyoBiomeFeatures;
import dev.xkmc.gensokyolegacy.init.data.structure.GLStructureGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLWorldGen;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLNaturalBlocks;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.data.worldgen.placement.CavePlacements;
import net.minecraft.data.worldgen.placement.OrePlacements;
import net.minecraft.data.worldgen.placement.VegetationPlacements;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.*;

import java.util.List;

/**
 * The cold dry cell of the lower ground in {@code doc/design/biome/gensokyo_biomes.md}: the scrubby barrens
 * the temple sits in, with a little extra gold in it.
 * <p>
 * What the badlands base has no room for, it takes back itself: six locust a chunk over the dry waste, and one of
 * three hand-built tombs every dozen chunks. A temple does not leave its grounds tidy.
 * <p>
 * The pools are the one thing the dry waste has that the badlands base does not: a temple keeps its water, and the
 * lilies in it are the mod's own.
 *
 * @see "doc/design/biome/gensokyo_biomes.md"
 */
public class MyourenTempleBarrensBiomeGen extends AbstractBiomeGen {

	public static final ResourceKey<Biome> KEY = biome("myouren_temple_barrens");

	/** The lake's half-width plus its rim: the pool must stay clear of the temple's wall ring. */
	private static final int LAKE_CLEARANCE = 11;

	/** The widest locust template is 13 blocks across, so its crown reaches six blocks from the trunk. */
	private static final int LOCUST_CLEARANCE = 6;

	/** The widest tomb template is 4 blocks across, so it reaches two blocks from its anchor. */
	private static final int TOMB_CLEARANCE = 2;

	private static final ResourceKey<ConfiguredFeature<?, ?>> BARRENS_SCRUB = cf("barrens_scrub");
	private static final ResourceKey<PlacedFeature> BARRENS_SCRUB_PF = pf("barrens_scrub");
	private static final ResourceKey<ConfiguredFeature<?, ?>> TOWER_GRASS = cf("barrens_tower_grass");
	private static final ResourceKey<PlacedFeature> TOWER_GRASS_PF = pf("barrens_tower_grass");
	private static final ResourceKey<ConfiguredFeature<?, ?>> TOMB = cf("barrens_tomb");
	private static final ResourceKey<PlacedFeature> TOMB_PF = pf("barrens_tomb");
	private static final ResourceKey<PlacedFeature> LOCUST_TREES_PF = pf("barrens_locust_trees");
	private static final ResourceKey<ConfiguredFeature<?, ?>> GOLDEN_LOTUS = cf("barrens_golden_lotus");
	private static final ResourceKey<PlacedFeature> GOLDEN_LOTUS_PF = pf("barrens_golden_lotus");

	/**
	 * The barrens' own pools, dug into the waste the way the magical forest's pond is dug into its floor.
	 * <p>
	 * A dry place with standing water in it is odd, and that is the point: a temple's grounds keep their water, and
	 * the lilies in it are the mod's own.
	 */
	private static final ResourceKey<ConfiguredFeature<?, ?>> LAKE = cf("barrens_lake");
	private static final ResourceKey<PlacedFeature> LAKE_PF = pf("barrens_lake");

	public MyourenTempleBarrensBiomeGen() {
		super(KEY);
	}

	@Override
	protected Biome build(BootstrapContext<Biome> ctx) {
		return biome(true, 0.2f, 0.2f, 0x617fc1, 0x414d88, 0x5c78ac, 0x5a7182, 0x6f875a, 0x587c4d,
				new MobSpawnSettings.Builder(),
				layers(ctx)
						.lakes(join(LAVA_LAKES, List.of(LAKE_PF)))
						.ores(join(OVERWORLD_ORES, List.of(OrePlacements.ORE_GOLD_EXTRA), OVERWORLD_DISKS))
						.springs(SPRINGS)
						.vegetation(List.of(LOCUST_TREES_PF,
								CavePlacements.GLOW_LICHEN,
								VegetationPlacements.BROWN_MUSHROOM_NORMAL,
								VegetationPlacements.RED_MUSHROOM_NORMAL,
								GOLDEN_LOTUS_PF, TOWER_GRASS_PF, BARRENS_SCRUB_PF,
								TOMB_PF))
						.topLayer(FREEZE_TOP_LAYER), null);
	}

	@Override
	protected void configured(BootstrapContext<ConfiguredFeature<?, ?>> ctx) {
		FeatureUtils.register(ctx, BARRENS_SCRUB, Feature.RANDOM_PATCH, onDirt(80, new Palette()
				.add(Blocks.CORNFLOWER, 1)
				.add(Blocks.DANDELION, 1)
				.add(Blocks.AZURE_BLUET, 1)
				.add(Blocks.OXEYE_DAISY, 1)
				.add(GLNaturalBlocks.TOWER_GRASS_SMALL, 2)
				.add(GLNaturalBlocks.TOWER_GRASS_LARGE, 2)
				.add(GLNaturalBlocks.SPOOKY_BUSH, 8)
				.add(Blocks.SHORT_GRASS, 64).build()));
		// flower type, not a plain patch: this is the one the barrens' grass bonemeal grows
		FeatureUtils.register(ctx, TOWER_GRASS, Feature.FLOWER, onDirt(16,
				new Palette().add(GLNaturalBlocks.TOWER_GRASS_SMALL, 1).build()));
		// the temple's own flower: mostly the two low sizes, and a large one in five
		BlockState lotus = GLNaturalBlocks.GOLDEN_LOTUS.get().defaultBlockState();
		FeatureUtils.register(ctx, GOLDEN_LOTUS, Feature.RANDOM_PATCH, patch(6, 7, 3, new Palette()
						.add(lotus.setValue(GoldenLotusBlock.SIZE, 0), 40)
						.add(lotus.setValue(GoldenLotusBlock.SIZE, 1), 40)
						.add(lotus.setValue(GoldenLotusBlock.SIZE, GoldenLotusBlock.LARGE), 20).build(),
				GLWorldGen.GOLDEN_LOTUS.get()));
		// three hand-built tomb plots: a grave, its lanterns and the offerings left on it
		var tombs = SimpleWeightedRandomList.<ResourceLocation>builder();
		for (int i = 1; i <= 3; i++) {
			tombs.add(GensokyoLegacy.loc("biome/graveyard/tomb_0" + i), 1);
		}
		FeatureUtils.register(ctx, TOMB, GLWorldGen.TEMPLATE_STRUCTURE.get(), new TemplateFeatureConfig(
				tombs.build(), TemplateFeatureConfig.NO_PROCESSORS, BlockTags.DIRT, 2, 0, 0, 0, List.of()));
		// the pool: a small one dug into the waste, with the mod's lilies on it
		FeatureUtils.register(ctx, LAKE, GLWorldGen.LAKE.get(), new LakeConfig(
				LakeConfig.Mode.SURFACE, 0,
				new LakeConfig.Shape(2, 18, 6, 3, 5, 6, 2),
				new LakeConfig.Material(Blocks.WATER.defaultBlockState(), Blocks.CLAY.defaultBlockState(),
						Blocks.COARSE_DIRT.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState()),
				List.of(new LakeConfig.Deco(LakeConfig.Target.FLOATING,
						GensokyoBiomeFeatures.lilies(), Blocks.AIR.defaultBlockState(), 0.2f, BlockTags.DIRT))));
	}

	@Override
	protected void placed(Registrar reg) {
		reg.trees(LOCUST_TREES_PF, reg.feature(TreeType.LOCUST.cfKey), CountPlacement.of(2),
				avoid(reg, LOCUST_CLEARANCE));
		reg.cover(TOWER_GRASS_PF, reg.feature(TOWER_GRASS), CountPlacement.of(2));
		reg.cover(BARRENS_SCRUB_PF, reg.feature(BARRENS_SCRUB), CountPlacement.of(8));
		reg.cover(GOLDEN_LOTUS_PF, reg.feature(GOLDEN_LOTUS),RarityFilter.onAverageOnceEvery(8));
		reg.floor(TOMB_PF, reg.feature(TOMB), RarityFilter.onAverageOnceEvery(12), avoid(reg, TOMB_CLEARANCE));
		// the pool, dug into the waste: a rarer pond than the magical forest's, because the barrens is a wide dry place
		reg.placed(LAKE_PF, reg.feature(LAKE), RarityFilter.onAverageOnceEvery(3), InSquarePlacement.spread(),
				avoid(reg, LAKE_CLEARANCE),
				HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES),
				SurfaceWaterDepthFilter.forMaxDepth(0), BiomeFilter.biome());
	}

	private static AvoidStructuresFilter avoid(Registrar reg, int clearance) {
		var lookup = reg.ctx().lookup(Registries.STRUCTURE);
		var temple = lookup.getOrThrow(ResourceKey.create(Registries.STRUCTURE, GLStructureGen.MYOUREN_TEMPLE));
		var graveyard = lookup.getOrThrow(ResourceKey.create(Registries.STRUCTURE, GLStructureGen.SMALL_GRAVEYARD));
		return new AvoidStructuresFilter(HolderSet.direct(temple, graveyard), clearance);
	}

}