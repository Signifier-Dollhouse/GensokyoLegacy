package dev.xkmc.gensokyolegacy.init.data.structure;

import dev.xkmc.gensokyolegacy.compat.datagen.DataProviderInitializer;
import dev.xkmc.gensokyolegacy.compat.l2lib.datamap.DataMapConfigs;
import dev.xkmc.gensokyolegacy.content.attachment.character.CharacterConfig;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.BedData;
import dev.xkmc.gensokyolegacy.content.attachment.home.datamap.StructureConfig;
import dev.xkmc.gensokyolegacy.content.worldgen.structure.MultiSpreadPlacement;
import dev.xkmc.gensokyolegacy.content.worldgen.structure.terrain.BastionHeightCheck;
import dev.xkmc.gensokyolegacy.content.worldgen.structure.terrain.UniformHeightCheck;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.biome.GLBiomeGen;
import dev.xkmc.gensokyolegacy.init.data.structure.helper.*;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.l2library.serial.config.ConfigDataProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraftforge.common.util.Lazy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class GLStructureGen {

	// Structure ids, public because other classes name them: visit chat is written per
	// host, so a guest says different things at each, and the barrens' features avoid them.
	public static final ResourceLocation CIRNO_NEST = GensokyoLegacy.loc("cirno_nest");
	public static final ResourceLocation HAKUREI_SHRINE = GensokyoLegacy.loc("hakurei_shrine");
	public static final ResourceLocation MARISA_HOUSE = GensokyoLegacy.loc("marisa_house");
	public static final ResourceLocation MORICHIKA_SHOP = GensokyoLegacy.loc("morichika_shop");
	public static final ResourceLocation ALICE_HOUSE = GensokyoLegacy.loc("alice_house");
	public static final ResourceLocation MYOUREN_TEMPLE = GensokyoLegacy.loc("myouren_temple");
	public static final ResourceLocation MYSTIA_HOUSE = GensokyoLegacy.loc("mystia_house");
	public static final ResourceLocation SMALL_GRAVEYARD = GensokyoLegacy.loc("small_graveyard");

	// Marisa's house and Kourindou share one structure set: every region picks one of 4 slots (FlatCheckStructure
	// setIndex/setCount gate), so they never spawn too close; slots 2-3 are reserved and the total must never change.
	private static final ResourceLocation FOREST_HOUSES = GensokyoLegacy.loc("magical_forest_houses");
	private static final int FOREST_HOUSES_TOTAL = 4;

	private static List<StructStructure> initStructures() {
		return List.of(
				// Cirno's ice nest in the snowy biomes (13x8x13, bed at (10,1,7)-(10,1,8), door seals z0-1 gap):
				// one attempt per region: it is 32 chunks wide and the dome 13 across, so extra attempts buy nothing.
				new StructStructure(
						CIRNO_NEST, GLBiomeGen.CIRNO_NEST, 32, 1,
						StructureConfigBuilder.cirno(),
						List.of(new StructBed(
								GLEntities.CIRNO,
								CharacterConfig.forStructure(6000, 12000, 12, 30),
								GLBlocks.Beds.CIRNO.holder()
						)),
						new StructFlatBuilding(GLStructureLootGen.loot(CIRNO_NEST), Map.of(),
								new UniformHeightCheck(5), 32, 8),
						// its own set: the nest is in the snowy biomes and shares
						// no region with the magical forest houses
						CIRNO_NEST
				),
				// Marisa's house in the modded magical forest (template 30x13x25, bed at local (4,6,16)-(5,6,16))
				new StructStructure(
						MARISA_HOUSE, GLBiomeGen.MARISA_HOUSE, 32, 24,
						StructureConfigBuilder.marisa(),
						List.of(new StructBed(
								GLEntities.MARISA,
								CharacterConfig.forStructure(6000, 12000, 12, 30),
								GLBlocks.Beds.MARISA.holder()
						)),
						visits(Map.of(
								GLEntities.ALICE.get(), visit(0.20f, 2400, 3600),
								GLEntities.KAWASHIRO_NITORI.get(), visit(0.30f, 2400, 6000)
						)),
						new StructFlatBuilding(GLStructureLootGen.loot(MARISA_HOUSE), Map.of(),
								new UniformHeightCheck(5), 60, 8),
						FOREST_HOUSES
				),
				// Hakurei shrine jigsaw in the modded sakura forest (root 19x14x19, bed at local (5,2,12)-(5,2,13))
				new StructStructure(
						HAKUREI_SHRINE, GLBiomeGen.HAKUREI_SHRINE, 32, 24,
						StructureConfigBuilder.hakurei(),
						List.of(new StructBed(
								GLEntities.REIMU,
								CharacterConfig.forStructure(6000, 12000, 16, 30),
								GLBlocks.Beds.REIMU.holder()
						)),
						visits(Map.of(
								GLEntities.MARISA.get(), visit(0.20f, 2400, 3600),
								GLEntities.KAWASHIRO_NITORI.get(), visit(0.30f, 2400, 6000),
								GLEntities.IBUKI_SUIKA.get(), visit(0.50f, 2400, 6000))),
						StructFlatJigsawBuilding.builder(6)
								.rigid("root", "road", "gate", "warehouse")
								.flexible("path0", "path1", "path2", "path3", "path4", "path5")
								.rigid("stone", "tree0", "tree1", "tree2", "tree2_top", "tree3")
								.processors(part -> GLStructureLootGen.lootPart(HAKUREI_SHRINE, part))
								.terrain(new UniformHeightCheck(5))
								.maxDistanceFromCenter(80)
								.safetyRadius(8)
								.build(),
						// its own set: the shrine is not part of the forest houses
						HAKUREI_SHRINE
				),
				// Mystia's house in the sakura forest (root 12x9x11, bed at local (7,2,8)-(8,2,8); a path runs
				// west to the food cart). A secondary of the shrine's set: it only fills the regions where the
				// shrine placed nothing.
				new StructStructure(
						MYSTIA_HOUSE, GLBiomeGen.HAKUREI_SHRINE, 32, 24,
						StructureConfigBuilder.mystia(),
						List.of(new StructBed(
								GLEntities.MYSTIA_LORELEI,
								CharacterConfig.forStructure(6000, 12000, 12, 30),
								GLBlocks.Beds.MYSTIA.holder()
						)),
						StructFlatJigsawBuilding.builder(6)
								.rigid("root")
								.flexible("path")
								.rigid("food_cart")
								.processors(part -> GLStructureLootGen.lootPart(MYSTIA_HOUSE, part))
								.terrain(new UniformHeightCheck(5))
								.maxDistanceFromCenter(32)
								.role(Role.SECONDARY)
								.build(),
						HAKUREI_SHRINE
				),
				// Kourindou (Morichika's shop) in the modded magical forest (template 33x18x33, bed at local
				// (27,8,16)-(27,8,17))
				new StructStructure(
						MORICHIKA_SHOP, GLBiomeGen.MORICHIKA_SHOP, 32, 24,
						StructureConfigBuilder.morichika(),
						List.of(new StructBed(
								GLEntities.MORICHIKA,
								CharacterConfig.forStructure(6000, 12000, 12, 30),
								GLBlocks.Beds.MORICHIKA.holder()
						)),
						visits(Map.of(
								GLEntities.REIMU.get(), visit(0.30f, 2400, 6000),
								GLEntities.MARISA.get(), visit(0.30f, 2400, 6000),
								GLEntities.IZAYOI_SAKUYA.get(), visit(0.30f, 2400, 6000),
								GLEntities.KAWASHIRO_NITORI.get(), visit(0.30f, 2400, 6000)
						)),
						new StructFlatBuilding(GLStructureLootGen.loot(MORICHIKA_SHOP), Map.of(),
								new UniformHeightCheck(5), 64, 8),
						FOREST_HOUSES
				),
				// Alice's house in the magical forest (root 29x23x18, bed at (12,6,6)-(12,6,7)). Five jigsaw parts
				// hang off the root (gate, garden, path, tree, backyard), all on solid ground, so all are rigid.
				new StructStructure(
						ALICE_HOUSE, GLBiomeGen.ALICE_HOUSE, 32, 24,
						StructureConfigBuilder.alice(),
						List.of(new StructBed(
								GLEntities.ALICE,
								CharacterConfig.forStructure(6000, 12000, 12, 30),
								GLBlocks.Beds.ALICE.holder()
						)),
						visits(Map.of(
								GLEntities.MARISA.get(), visit(0.40f, 2400, 6000),
								GLEntities.KAWASHIRO_NITORI.get(), visit(0.30f, 2400, 6000)
						)),
						StructFlatJigsawBuilding.builder(6)
								.rigid("root", "gate", "garden", "path", "tree", "backyard")
								.processors(part -> GLStructureLootGen.lootPart(ALICE_HOUSE, part))
								.terrain(new UniformHeightCheck(5))
								.maxDistanceFromCenter(80)
								.safetyRadius(8)
								.build(),
						FOREST_HOUSES
				),
				// Myouren Temple, the barrens' only structure (assembled 89x27x97 from 29 jigsaw parts): the
				// main hall and its wings, the bedroom blocks, the gate and bell tower, the wall ring and the
				// pond. All parts use RIGID projection so their assembled offsets are preserved. Byakuren,
				// Minamitsu and Nazrin live in the temple; Nue only visits, so she has no bed here.
				new StructStructure(
						MYOUREN_TEMPLE, GLBiomeGen.MYOUREN_TEMPLE, 32, 24,
						StructureConfigBuilder.myouren(),
						List.of(
								new StructBed(
										GLEntities.MINAMITSU,
										CharacterConfig.forStructure(6000, 12000, 16, 30),
										GLBlocks.Beds.MINAMITSU.holder()
								),
								new StructBed(
										GLEntities.HIJIRI_BYAKUREN,
										CharacterConfig.forStructure(6000, 12000, 16, 30),
										GLBlocks.Beds.BYAKUREN.holder()
								),
								new StructBed(
										GLEntities.NAZRIN,
										CharacterConfig.forStructure(6000, 12000, 16, 30),
										GLBlocks.Beds.NAZRIN.holder()
								)
						),
						visits(Map.of(
								GLEntities.HOUJUU_NUE.get(), visit(0.50f, 6000, 9000),
								GLEntities.KAWASHIRO_NITORI.get(), visit(0.30f, 2400, 6000)
						)),
						StructFlatJigsawBuilding.builder(6)
								.rigid("root", "gate", "path", "pond", "bell", "roof", "roof_3",
										"room_0", "room_1", "room_2", "room_3", "room_4", "side_0",
										"stair_0", "stair_1",
										"tree_0", "tree_1", "tree_2", "tree_3", "tree_4",
										"wall_0", "wall_1", "wall_2", "wall_3", "wall_4", "wall_5", "wall_6", "wall_7", "wall_8")
								.processors(part -> GLStructureLootGen.lootPart(MYOUREN_TEMPLE, part))
								.terrain(new BastionHeightCheck(GensokyoLegacy.loc("myouren_temple/gate"), 4, 6,
										Blocks.COBBLESTONE.defaultBlockState()))
								.maxDistanceFromCenter(96)
								.safetyRadius(8)
								.build(),
						MYOUREN_TEMPLE
				),
				// The barrens' fallback (template 12x8x20): it fills the candidates the temple's own fit rejected,
				// and yields to the temple's start. It shares the temple's set and biome tag, but is no home.
				new StructStructure(
						SMALL_GRAVEYARD, GLBiomeGen.MYOUREN_TEMPLE, 32, 24,
						StructureConfig.builder(), List.of(),
						new StructFallbackSingleBuilding(
								GensokyoLegacy.loc("biome/graveyard/small_graveyard"),
								List.of(), Map.of(), new UniformHeightCheck(5), 32),
						MYOUREN_TEMPLE
				)
		);
	}

	/**
	 * A guest slot: the share of days the character shows up at all, and how long she stays when she does.
	 * The window inside the day is derived from the structure position and the day - see {@code VisitTable}.
	 */
	private static StructureConfig.CharacterVisit visit(float chance, int minStay, int maxStay) {
		return new StructureConfig.CharacterVisit(chance, minStay, maxStay);
	}

	private static LinkedHashMap<EntityType<?>, StructureConfig.CharacterVisit> visits(
			Map<EntityType<?>, StructureConfig.CharacterVisit> visits) {
		return new LinkedHashMap<>(visits);
	}

	private static final Supplier<List<StructStructure>> STRUCTURES = Lazy.of(GLStructureGen::initStructures);

	public static void dataMap(ConfigDataProvider.Collector collector) {
		var beds = new DataMapConfigs.Beds();
		var entities = new DataMapConfigs.Characters();
		var structures = new DataMapConfigs.Structures();
		for (var e : STRUCTURES.get()) {
			// A tiny structure is not a home: it has no bed, no resident and no visit table.
			if (e.building().role() == Role.TINY) {
				continue;
			}
			var config = e.config();
			for (var bedData : e.beds()) {
				for (var bed : bedData.bed())
					beds.values.put(bed.unwrapKey().orElseThrow().location(), new BedData(bedData.entity().value()));
				entities.values.put(BuiltInRegistries.ENTITY_TYPE.getKey(bedData.entity().value()),
						bedData.data().withId(e.id()));
				config.addEntity(bedData.entity().value());
			}
			for (var entry : e.visits().entrySet())
				config.visit(entry.getKey(), entry.getValue());
			structures.values.put(e.id(), config.build());
		}

		collector.add(GLMeta.BED_DATA.entry(), GensokyoLegacy.loc("main"), beds);
		collector.add(GLMeta.ENTITY_DATA.entry(), GensokyoLegacy.loc("main"), entities);
		collector.add(GLMeta.STRUCTURE_DATA.entry(), GensokyoLegacy.loc("main"), structures);
	}

	public static void init(DataProviderInitializer init) {
		init.add(Registries.PROCESSOR_LIST, ctx -> {
			for (var e : STRUCTURES.get()) {
				e.building().registerProcessors(ctx, e.id());
			}
		});
		init.add(Registries.TEMPLATE_POOL, ctx -> {
			for (var e : STRUCTURES.get()) {
				e.building().registerTemplatePools(ctx, e.id());
			}
		});
		init.add(Registries.STRUCTURE, ctx -> {
			var groups = groups();
			for (var e : STRUCTURES.get()) {
				var biome = ctx.lookup(Registries.BIOME).getOrThrow(e.biomes());
				var role = e.building().role();
				var members = groups.get(e.set());
				var sameTier = ofRole(members, role);
				var set = role == Role.TINY
						? SetContext.tiny(e)
						: SetContext.of(e, sameTier, setTotal(e.set(), role, sameTier));
				e.building().registerStructure(ctx, e.id(), biome, set);
			}
		});
		init.add(Registries.STRUCTURE_SET, ctx -> {
			for (var entry : groups().entrySet()) {
				var members = entry.getValue();
				var primaries = ofRole(members, Role.PRIMARY);
				if (primaries.isEmpty()) {
					throw new IllegalStateException("structures sharing set " + entry.getKey() +
							" must include at least one primary member");
				}
				var first = primaries.get(0);
				for (var e : members) {
					if (e.spacing() != first.spacing() || e.attempts() != first.attempts()) {
						throw new IllegalStateException("structures sharing set " + entry.getKey() +
								" must use the same spacing/attempts");
					}
				}
				for (var e : primaries) {
					if (e.building().safetyRadius() != first.building().safetyRadius()) {
						throw new IllegalStateException("primary structures sharing set " + entry.getKey() +
								" must use the same safety radius");
					}
				}
				var entries = members.stream()
						.map(e -> new StructureSet.StructureSelectionEntry(
								ctx.lookup(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, e.id())), 1))
						.toList();
				ctx.register(ResourceKey.create(Registries.STRUCTURE_SET, entry.getKey()), new StructureSet(
						entries, new MultiSpreadPlacement(first.spacing(), RandomSpreadType.LINEAR, first.salt(), first.attempts())));
			}
		});
	}

	private static LinkedHashMap<ResourceLocation, List<StructStructure>> groups() {
		var groups = new LinkedHashMap<ResourceLocation, List<StructStructure>>();
		for (var e : STRUCTURES.get()) {
			groups.computeIfAbsent(e.set(), k -> new ArrayList<>()).add(e);
		}
		return groups;
	}

	private static List<StructStructure> ofRole(List<StructStructure> members, Role role) {
		return members.stream().filter(e -> e.building().role() == role).toList();
	}

	private static int setTotal(ResourceLocation set, Role role, List<StructStructure> members) {
		if (set.equals(FOREST_HOUSES) && role == Role.PRIMARY) {
			if (members.size() > FOREST_HOUSES_TOTAL) {
				throw new IllegalStateException("forest houses exceed reserved total " + FOREST_HOUSES_TOTAL);
			}
			return FOREST_HOUSES_TOTAL;
		}
		return members.size();
	}

}
