package dev.xkmc.gensokyolegacy.init.data.loot;

import com.tterrag.registrate.providers.loot.RegistrateLootTableProvider;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

public class JoonLotteryLootGen {

	public static void genLoot(RegistrateLootTableProvider pvd) {
		pvd.addLootAction(LootContextParamSets.GIFT, c -> c.accept(GLItems.JOON_LOTTERY_LOOT,
				LootTable.lootTable().withPool(LootPool.lootPool()
						.setRolls(ConstantValue.exactly(1))
						.add(prize(64, 2))
						.add(prize(21, 8))
						.add(prize(10, 15))
						.add(prize(7, 20))
						.add(prize(3, 30))
						.add(prize(1, 25)))));
	}

	private static LootItem.Builder<?> prize(int count, int weight) {
		return LootItem.lootTableItem(GLItems.COIN).setWeight(weight)
				.apply(SetItemCountFunction.setCount(ConstantValue.exactly(count)));
	}

}
