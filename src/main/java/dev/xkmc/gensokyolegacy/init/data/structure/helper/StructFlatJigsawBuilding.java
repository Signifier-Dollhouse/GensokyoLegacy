package dev.xkmc.gensokyolegacy.init.data.structure.helper;

import com.mojang.datafixers.util.Pair;
import dev.xkmc.gensokyolegacy.content.worldgen.structure.FlatCheckStructure;
import dev.xkmc.gensokyolegacy.content.worldgen.structure.GLSinglePiece;
import dev.xkmc.gensokyolegacy.content.worldgen.structure.SecondaryStructure;
import dev.xkmc.gensokyolegacy.content.worldgen.structure.terrain.TerrainPredicate;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Flat-check structure with multiple jigsaw pools. Registers one template pool per part at
 * {@code <id>/<part>} and starts generation from the first part (root). Rigid parts use RIGID projection,
 * flexible parts (hakurei paths) use TERRAIN_MATCHING.
 */
public record StructFlatJigsawBuilding(
		int maxDepth,
		List<Part> parts,
		Map<MobCategory, StructureSpawnOverride> spawns,
		TerrainPredicate terrain,
		int maxDistanceFromCenter,
		int safetyRadius,
		Role role
) implements StructBuilding {

	public StructFlatJigsawBuilding(int maxDepth, List<Part> parts, Map<MobCategory, StructureSpawnOverride> spawns,
									TerrainPredicate terrain, int maxDistanceFromCenter, int safetyRadius) {
		this(maxDepth, parts, spawns, terrain, maxDistanceFromCenter, safetyRadius, Role.PRIMARY);
	}

	public static Builder builder(int maxDepth) {
		return new Builder(maxDepth);
	}

	public record Part(
			String id, boolean rigid,
			List<StructureProcessor> processors
	) {

	}

	/**
	 * Appends parts in call order, so the first added part stays the root and the declaration order is preserved.
	 */
	public static class Builder {

		private final int maxDepth;
		private final List<Part> parts = new ArrayList<>();
		private final List<Function<String, List<StructureProcessor>>> processorFactories = new ArrayList<>();
		private Map<MobCategory, StructureSpawnOverride> spawns = Map.of();
		private TerrainPredicate terrain;
		private int maxDistanceFromCenter;
		private int safetyRadius;
		private Role role = Role.PRIMARY;

		private Builder(int maxDepth) {
			this.maxDepth = maxDepth;
		}

		public Builder part(String id, boolean rigid) {
			return part(id, rigid, List.of());
		}

		public Builder part(String id, boolean rigid, List<StructureProcessor> processors) {
			parts.add(new Part(id, rigid, processors));
			return this;
		}

		public Builder rigid(String... ids) {
			for (var id : ids) part(id, true);
			return this;
		}

		public Builder flexible(String... ids) {
			for (var id : ids) part(id, false);
			return this;
		}

		/**
		 * Adds the processors the factory returns for each part, after the part's own processors.
		 */
		public Builder processors(Function<String, List<StructureProcessor>> factory) {
			this.processorFactories.add(factory);
			return this;
		}

		public Builder spawns(Map<MobCategory, StructureSpawnOverride> spawns) {
			this.spawns = spawns;
			return this;
		}

		public Builder terrain(TerrainPredicate terrain) {
			this.terrain = terrain;
			return this;
		}

		public Builder maxDistanceFromCenter(int maxDistanceFromCenter) {
			this.maxDistanceFromCenter = maxDistanceFromCenter;
			return this;
		}

		public Builder safetyRadius(int safetyRadius) {
			this.safetyRadius = safetyRadius;
			return this;
		}

		public Builder role(Role role) {
			this.role = role;
			return this;
		}

		public StructFlatJigsawBuilding build() {
			var all = parts.stream().map(e -> {
				var list = new ArrayList<>(e.processors());
				for (var factory : processorFactories)
					list.addAll(factory.apply(e.id()));
				return new Part(e.id(), e.rigid(), List.copyOf(list));
			}).toList();
			return new StructFlatJigsawBuilding(maxDepth, all, spawns, terrain,
					maxDistanceFromCenter, safetyRadius, role);
		}

	}

	@Override
	public void registerTemplatePools(BootstrapContext<StructureTemplatePool> ctx, ResourceLocation id) {
		for (var e : parts) {
			var pid = id.withSuffix("/" + e.id);
			var empty = ctx.lookup(Registries.TEMPLATE_POOL)
					.getOrThrow(ResourceKey.create(Registries.TEMPLATE_POOL, ResourceLocation.withDefaultNamespace("empty")));
			var list = ctx.lookup(Registries.PROCESSOR_LIST)
					.getOrThrow(ResourceKey.create(Registries.PROCESSOR_LIST, pid));
			var proj = e.rigid() ? StructureTemplatePool.Projection.RIGID : StructureTemplatePool.Projection.TERRAIN_MATCHING;
			ctx.register(ResourceKey.create(Registries.TEMPLATE_POOL, pid), new StructureTemplatePool(empty, List.of(
					Pair.of(new GLSinglePiece(pid, list, proj), 1)
			)));
		}
	}

	@Override
	public void registerProcessors(BootstrapContext<StructureProcessorList> ctx, ResourceLocation id) {
		for (var e : parts) {
			var pid = id.withSuffix("/" + e.id);
			ctx.register(ResourceKey.create(Registries.PROCESSOR_LIST, pid),
					new StructureProcessorList(e.processors()));
		}
	}

	@Override
	public void registerStructure(BootstrapContext<Structure> ctx, ResourceLocation id, HolderSet.Named<Biome> biome, SetContext set) {
		var pool = ctx.lookup(Registries.TEMPLATE_POOL)
				.getOrThrow(ResourceKey.create(Registries.TEMPLATE_POOL, id.withSuffix("/" + parts().getFirst().id())));
		var settings = new Structure.StructureSettings(biome, spawns(),
				GenerationStep.Decoration.UNDERGROUND_DECORATION,
				terrain().needsBeardifier() ? TerrainAdjustment.NONE : TerrainAdjustment.BEARD_THIN);
		var ref = StructBuilding.setRef(set);
		if (role == Role.SECONDARY) {
			ctx.register(ResourceKey.create(Registries.STRUCTURE, id), new SecondaryStructure(
					settings, pool, maxDepth(), false, maxDistanceFromCenter(), terrain(),
					ref, set.setIndex(), set.setCount()
			));
			return;
		}
		ctx.register(ResourceKey.create(Registries.STRUCTURE, id), new FlatCheckStructure(
				settings, pool, maxDepth(), false, maxDistanceFromCenter(), terrain(),
				ref, safetyRadius(), set.setIndex(), set.setCount()
		));
	}

}
