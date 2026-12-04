package dev.xkmc.gensokyolegacy.init.data.structure;

import com.tterrag.registrate.providers.loot.RegistrateLootTableProvider;
import dev.xkmc.gensokyolegacy.content.worldgen.structure.SetDataProcessor;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLDecoBlocks;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.rule.blockentity.AppendLoot;
import net.minecraft.world.level.levelgen.structure.templatesystem.rule.blockentity.RuleBlockEntityModifier;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Supplier;

/**
 * Per-character container loot. Each room's containers are listed against the table it uses, so the template's own
 * inventory payload can be stripped before shipping; the loot table is the only source.
 */
public class GLStructureLootGen {

	private record Slot(ResourceLocation structure, String part, ResourceKey<LootTable> table,
						Supplier<LootTable.Builder> loot, List<Block> blocks) {
	}

	private static List<Slot> slots() {
		return List.of(
				new Slot(GLStructureGen.CIRNO_NEST, "", key("chests/cirno/barrel"),
						GLStructureLootGen::cirnoBarrel, List.of(Blocks.BARREL)),
				new Slot(GLStructureGen.MARISA_HOUSE, "", key("chests/marisa/chest"),
						GLStructureLootGen::marisaChest, List.of(Blocks.CHEST)),
				new Slot(GLStructureGen.MARISA_HOUSE, "", key("chests/marisa/barrel"),
						GLStructureLootGen::marisaBarrel, List.of(Blocks.BARREL)),
				new Slot(GLStructureGen.MARISA_HOUSE, "", key("chests/marisa/cabinet"),
						GLStructureLootGen::marisaCabinet, List.of(GLFurniture.DOOR_CABINET.get())),
				new Slot(GLStructureGen.MORICHIKA_SHOP, "", key("chests/morichika/chest"),
						GLStructureLootGen::morichikaChest, List.of(Blocks.CHEST)),
				new Slot(GLStructureGen.MORICHIKA_SHOP, "", key("chests/morichika/barrel"),
						GLStructureLootGen::morichikaBarrel, List.of(Blocks.BARREL)),
				new Slot(GLStructureGen.MYSTIA_HOUSE, "root", key("chests/mystia/cabinet"),
						GLStructureLootGen::mystiaCabinet, List.of(GLFurniture.DRAWER_CABINET.get())),
				new Slot(GLStructureGen.MYSTIA_HOUSE, "food_cart", key("chests/mystia/chest"),
						GLStructureLootGen::mystiaChest, List.of(Blocks.CHEST, Blocks.WHITE_SHULKER_BOX)),
				new Slot(GLStructureGen.HAKUREI_SHRINE, "root", key("chests/reimu/chest"),
						GLStructureLootGen::reimuChest, List.of(Blocks.CHEST)),
				new Slot(GLStructureGen.HAKUREI_SHRINE, "root", key("chests/reimu/barrel"),
						GLStructureLootGen::reimuBarrel, List.of(Blocks.BARREL)),
				new Slot(GLStructureGen.HAKUREI_SHRINE, "root", key("chests/reimu/cabinet"),
						GLStructureLootGen::reimuCabinet,
						List.of(GLFurniture.DOOR_CABINET.get(), GLFurniture.DRAWER_CABINET.get())),
				new Slot(GLStructureGen.HAKUREI_SHRINE, "warehouse", key("chests/reimu/chest"),
						GLStructureLootGen::reimuChest, List.of(Blocks.CHEST)),
				new Slot(GLStructureGen.HAKUREI_SHRINE, "warehouse", key("chests/reimu/barrel"),
						GLStructureLootGen::reimuBarrel, List.of(Blocks.BARREL)),
				new Slot(GLStructureGen.ALICE_HOUSE, "root", key("chests/alice/barrel"),
						GLStructureLootGen::aliceBarrel, List.of(Blocks.BARREL)),
				new Slot(GLStructureGen.ALICE_HOUSE, "root", key("chests/alice/cabinet"),
						GLStructureLootGen::aliceCabinet,
						List.of(GLFurniture.DOOR_CABINET.get(), GLFurniture.DRAWER_CABINET.get())),
				new Slot(GLStructureGen.MYOUREN_TEMPLE, "room_0", key("chests/nazrin/chest"),
						GLStructureLootGen::nazrinChest, List.of(Blocks.CHEST)),
				new Slot(GLStructureGen.MYOUREN_TEMPLE, "room_2", key("chests/shou/cabinet"),
						GLStructureLootGen::shouCabinet,
						List.of(GLFurniture.DOOR_CABINET.get(), GLFurniture.DRAWER_CABINET.get())),
				new Slot(GLStructureGen.MYOUREN_TEMPLE, "room_3", key("chests/minamitsu/barrel"),
						GLStructureLootGen::minamitsuBarrel, List.of(Blocks.BARREL)),
				new Slot(GLStructureGen.MYOUREN_TEMPLE, "room_4", key("chests/byakuren/barrel"),
						GLStructureLootGen::byakurenBarrel, List.of(Blocks.BARREL)),
				new Slot(GLStructureGen.MYOUREN_TEMPLE, "room_4", key("chests/byakuren/cabinet"),
						GLStructureLootGen::byakurenCabinet,
						List.of(GLFurniture.DOOR_CABINET.get(), GLFurniture.DRAWER_CABINET.get())),
				// a storeroom barrel, not in any resident's room
				new Slot(GLStructureGen.MYOUREN_TEMPLE, "wall_7", key("chests/myouren_temple/barrel"),
						GLStructureLootGen::myourenBarrel, List.of(Blocks.BARREL))
		);
	}

	private static ResourceKey<LootTable> key(String id) {
		return ResourceKey.create(Registries.LOOT_TABLE, GensokyoLegacy.loc(id));
	}

	/**
	 * Loot for a single-template structure.
	 */
	public static List<StructureProcessor> loot(ResourceLocation structure) {
		return build(structure, "");
	}

	/**
	 * Loot for one jigsaw part.
	 */
	public static List<StructureProcessor> lootPart(ResourceLocation structure, String part) {
		return build(structure, part);
	}

	private static List<StructureProcessor> build(ResourceLocation structure, String part) {
		var map = new LinkedHashMap<Block, RuleBlockEntityModifier>();
		for (var slot : slots()) {
			if (!slot.structure().equals(structure) || !slot.part().equals(part)) continue;
			for (var block : slot.blocks())
				map.put(block, new AppendLoot(slot.table()));
		}
		if (map.isEmpty()) return List.of();
		return List.of(new SetDataProcessor(map));
	}

	public static void genLoot(RegistrateLootTableProvider pvd) {
		var seen = new HashSet<ResourceKey<LootTable>>();
		for (var slot : slots()) {
			if (!seen.add(slot.table())) continue;
			pvd.addLootAction(LootContextParamSets.CHEST, c -> c.accept(slot.table(), slot.loot().get()));
		}
	}

	private static LootTable.Builder tableOf(LootPool.Builder... pools) {
		var builder = LootTable.lootTable();
		for (var pool : pools) builder.withPool(pool);
		return builder;
	}

	private static LootTable.Builder cirnoBarrel() {
		return tableOf(ice());
	}

	private static LootTable.Builder marisaChest() {
		return tableOf(magic());
	}

	private static LootTable.Builder marisaBarrel() {
		return tableOf(food());
	}

	private static LootTable.Builder marisaCabinet() {
		return tableOf(books(), magic());
	}

	private static LootTable.Builder morichikaChest() {
		return tableOf(tools(), valuables());
	}

	private static LootTable.Builder morichikaBarrel() {
		return tableOf(food());
	}

	private static LootTable.Builder mystiaCabinet() {
		return tableOf(food());
	}

	private static LootTable.Builder mystiaChest() {
		return tableOf(food());
	}

	private static LootTable.Builder reimuChest() {
		return tableOf(shrine());
	}

	private static LootTable.Builder reimuBarrel() {
		return tableOf(food());
	}

	private static LootTable.Builder reimuCabinet() {
		return tableOf(books());
	}

	private static LootTable.Builder aliceBarrel() {
		return tableOf(valuables());
	}

	private static LootTable.Builder aliceCabinet() {
		return tableOf(books(), dolls());
	}

	private static LootTable.Builder nazrinChest() {
		return tableOf(treasure());
	}

	private static LootTable.Builder shouCabinet() {
		return tableOf(temple());
	}

	private static LootTable.Builder minamitsuBarrel() {
		return tableOf(sailor());
	}

	private static LootTable.Builder byakurenBarrel() {
		return tableOf(vegan());
	}

	private static LootTable.Builder byakurenCabinet() {
		return tableOf(books(), temple());
	}

	private static LootTable.Builder myourenBarrel() {
		return tableOf(food());
	}

	private static LootPool.Builder valuables() {
		return getPool(3, 1)
				.add(getItem(Items.EMERALD, 1).setWeight(2))
				.add(getItem(Items.GOLD_NUGGET, 2, 4).setWeight(3))
				.add(getItem(Items.LAPIS_LAZULI, 2).setWeight(2))
				.add(getItem(Items.AMETHYST_SHARD, 2).setWeight(2))
				.add(getItem(Items.REDSTONE, 2, 4).setWeight(2))
				.add(getItem(Items.IRON_INGOT, 1, 2))
				.add(getItem(Items.PAPER, 2, 4));
	}

	private static LootPool.Builder food() {
		return getPool(3, 1)
				.add(getItem(Items.BREAD, 1, 3))
				.add(getItem(Items.APPLE, 1, 3))
				.add(getItem(Items.CARROT, 1, 3))
				.add(getItem(Items.POTATO, 1, 3))
				.add(getItem(Items.WHEAT, 1, 3))
				.add(getItem(Items.COOKIE, 1, 2).setWeight(2))
				.add(getItem(GLItems.MAGIC_CANDY.get(), 1, 2).setWeight(2))
				.add(getItem(Items.BAKED_POTATO, 1, 2))
				.add(getItem(Items.COOKED_COD, 1, 2))
				.add(getItem(Items.COOKED_PORKCHOP, 1, 2));
	}

	private static LootPool.Builder vegan() {
		return getPool(3, 1)
				.add(getItem(Items.BREAD, 1, 3))
				.add(getItem(Items.APPLE, 1, 3))
				.add(getItem(Items.CARROT, 1, 3))
				.add(getItem(Items.POTATO, 1, 3))
				.add(getItem(Items.WHEAT, 1, 3))
				.add(getItem(Items.BAKED_POTATO, 1, 2));
	}

	private static LootPool.Builder books() {
		return getPool(2, 1)
				.add(getItem(Items.BOOK, 1, 3))
				.add(getItem(Items.PAPER, 2, 5))
				.add(getItem(Items.STRING, 1, 3))
				.add(getItem(GLItems.MYSTICAL_STRAW.get(), 1, 3))
				.add(getItem(GLItems.MYSTICAL_THREAD.get(), 1, 2))
				.add(getItem(GLItems.MAGIC_BOOK.get(), 1).setWeight(2));
	}

	private static LootPool.Builder ice() {
		return getPool(4, 1)
				.add(getItem(GLDecoBlocks.ICE_BRICK_SET.block.get().asItem(), 4, 8))
				.add(getItem(GLDecoBlocks.ICE_BRICK_SET.slab.get().asItem(), 2, 4))
				.add(getItem(GLDecoBlocks.ICE_BRICK_SET.vertical.get().asItem(), 2, 4))
				.add(getItem(GLDecoBlocks.ICE_BRICK_SET.stairs.get().asItem(), 1, 2))
				.add(getItem(Items.PACKED_ICE, 2, 6))
				.add(getItem(Items.SNOWBALL, 4, 8))
				.add(getItem(GLItems.FROZEN_FROG_COLD.get(), 1))
				.add(getItem(GLItems.FROZEN_FROG_TEMPERATE.get(), 1))
				.add(getItem(GLItems.FROZEN_FROG_WARM.get(), 1))
				.add(getItem(GLItems.FAIRY_ICE_CRYSTAL.get(), 1, 2).setWeight(2));
	}

	private static LootPool.Builder magic() {
		return getPool(3, 1)
				.add(getItem(Items.REDSTONE, 2, 4).setWeight(3))
				.add(getItem(Items.GLOWSTONE_DUST, 2, 4).setWeight(2))
				.add(getItem(Items.LAPIS_LAZULI, 2).setWeight(2))
				.add(getItem(Items.AMETHYST_SHARD, 2).setWeight(2))
				.add(getItem(Items.COAL, 2, 4))
				.add(getItem(GLItems.MAGIC_BOOK.get(), 1).setWeight(2));
	}

	private static LootPool.Builder tools() {
		return getPool(3, 1)
				.add(getItem(Items.IRON_INGOT, 1, 3).setWeight(2))
				.add(getItem(Items.PAPER, 2, 4))
				.add(getItem(Items.STRING, 1, 3))
				.add(getItem(GLItems.MYSTICAL_THREAD.get(), 1, 2))
				.add(getItem(Items.BOOK, 1, 2));
	}

	private static LootPool.Builder sailor() {
		return getPool(3, 1)
				.add(getItem(Items.STRING, 1, 4).setWeight(2))
				.add(getItem(Items.IRON_INGOT, 1, 2).setWeight(2))
				.add(getItem(Items.COD, 1, 3))
				.add(getItem(Items.COOKED_COD, 1, 2))
				.add(getItem(Items.PAPER, 2, 4))
				.add(getItem(Items.EMERALD, 1));
	}

	private static LootPool.Builder dolls() {
		return getPool(2, 1)
				.add(getItem(Items.STRING, 2, 4).setWeight(2))
				.add(getItem(GLItems.MYSTICAL_STRAW.get(), 1, 3))
				.add(getItem(GLItems.MYSTICAL_THREAD.get(), 1, 3))
				.add(getItem(GLItems.MAGIC_BOOK.get(), 1).setWeight(2))
				.add(getItem(Items.ARMOR_STAND, 1))
				.add(getItem(Items.PAPER, 2, 4));
	}

	private static LootPool.Builder shrine() {
		return getPool(3, 1)
				.add(getItem(Items.PAPER, 2, 5).setWeight(3))
				.add(getItem(GLItems.COIN.get(), 1, 3).setWeight(2))
				.add(getItem(Items.EMERALD, 1).setWeight(2))
				.add(getItem(Items.GOLD_NUGGET, 2, 4))
				.add(getItem(Items.LAPIS_LAZULI, 2))
				.add(getItem(Items.REDSTONE, 2, 4));
	}

	private static LootPool.Builder temple() {
		return getPool(3, 1)
				.add(getItem(Items.PAPER, 2, 5).setWeight(2))
				.add(getItem(Items.BOOK, 1, 3).setWeight(2))
				.add(getItem(GLItems.MYSTICAL_THREAD.get(), 1, 3))
				.add(getItem(GLItems.GOLDEN_LOTUS_TEA.get(), 1))
				.add(getItem(Items.PUMPKIN_PIE, 1, 2));
	}

	private static LootPool.Builder treasure() {
		return getPool(3, 1)
				.add(getItem(GLItems.COIN.get(), 1, 4).setWeight(3))
				.add(getItem(Items.EMERALD, 1, 2).setWeight(2))
				.add(getItem(Items.GOLD_NUGGET, 2, 5).setWeight(2))
				.add(getItem(Items.LAPIS_LAZULI, 2, 3))
				.add(getItem(Items.AMETHYST_SHARD, 2, 3))
				.add(getItem(Items.IRON_INGOT, 1, 2));
	}

	public static LootPool.Builder getPool(int roll, int bonus) {
		return LootPool.lootPool().setRolls(ConstantValue.exactly((float) roll)).setBonusRolls(ConstantValue.exactly(bonus));
	}

	public static LootPoolSingletonContainer.Builder<?> getItem(Item item, int count) {
		return LootItem.lootTableItem(item).apply(SetItemCountFunction.setCount(ConstantValue.exactly((float) count)));
	}

	public static LootPoolSingletonContainer.Builder<?> getItem(Item item, int min, int max) {
		return LootItem.lootTableItem(item).apply(SetItemCountFunction.setCount(UniformGenerator.between((float) min, (float) max)));
	}

}
