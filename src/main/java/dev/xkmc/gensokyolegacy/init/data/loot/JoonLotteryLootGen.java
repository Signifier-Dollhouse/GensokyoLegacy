package dev.xkmc.gensokyolegacy.init.data.loot;

import com.tterrag.registrate.providers.loot.RegistrateLootTableProvider;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

public class JoonLotteryLootGen {

	public static final ResourceKey<LootTable> JOON_LOTTERY_LOOT =
			ResourceKey.create(Registries.LOOT_TABLE, GensokyoLegacy.loc("joon_lottery"));
	public static final ResourceKey<LootTable> JOON_LOTTERY_LOOT_LUCKY =
			ResourceKey.create(Registries.LOOT_TABLE, GensokyoLegacy.loc("joon_lottery_lucky"));

	public static void genLoot(RegistrateLootTableProvider pvd) {
		pvd.addLootAction(LootContextParamSets.GIFT, c -> c.accept(JOON_LOTTERY_LOOT,
				LootTable.lootTable().withPool(LootPool.lootPool()
						.setRolls(ConstantValue.exactly(1))
						.add(prize(64, 10))
						.add(prize(21, 20))
						.add(prize(10, 40))
						.add(prize(7, 80))
						.add(prize(3, 350))
						.add(prize(1, 500)))));

		pvd.addLootAction(LootContextParamSets.GIFT, c -> c.accept(JOON_LOTTERY_LOOT_LUCKY,
				LootTable.lootTable().withPool(LootPool.lootPool()
						.setRolls(ConstantValue.exactly(1))
						.add(prize(64, 5))
						.add(prize(21, 10))
						.add(prize(10, 25))
						.add(prize(7, 100))
						.add(prize(3, 330))
						.add(prize(1, 530)))));
	}

	private static LootItem.Builder<?> prize(int count, int weight) {
		return LootItem.lootTableItem(GLItems.COIN).setWeight(weight)
				.apply(SetItemCountFunction.setCount(ConstantValue.exactly(count)));
	}

}
