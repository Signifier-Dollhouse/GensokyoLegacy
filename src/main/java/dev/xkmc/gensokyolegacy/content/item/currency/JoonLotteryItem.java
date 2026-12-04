package dev.xkmc.gensokyolegacy.content.item.currency;

import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import dev.xkmc.gensokyolegacy.init.data.loot.JoonLotteryLootGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLCriteriaTriggers;
import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public class JoonLotteryItem extends Item {

	public JoonLotteryItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!(level instanceof ServerLevel server)) return InteractionResultHolder.success(stack);
		boolean lucky = player.hasEffect(GLEffects.LOOTING)
				|| player.getAttributeValue(Attributes.LUCK) >= GLModConfig.SERVER.joonLotteryLuckThreshold.get();
		var table = lucky ? JoonLotteryLootGen.JOON_LOTTERY_LOOT_LUCKY : JoonLotteryLootGen.JOON_LOTTERY_LOOT;
		var params = new LootParams.Builder(server)
				.withParameter(LootContextParams.ORIGIN, player.position())
				.withParameter(LootContextParams.THIS_ENTITY, player)
				.create(LootContextParamSets.GIFT);
		var items = server.getServer().reloadableRegistries()
				.getLootTable(table).getRandomItems(params);
		if (items.isEmpty()) return InteractionResultHolder.pass(stack);
		ItemStack reward = items.getFirst();
		if (player instanceof ServerPlayer sp && reward.is(GLItems.COIN.get())) {
			GLCriteriaTriggers.JOON_LOTTERY_WIN.get().trigger(sp, reward.getCount());
		}
		if (stack.getCount() == 1) return InteractionResultHolder.success(reward);
		stack.shrink(1);
		player.getInventory().placeItemBackInInventory(reward);
		return InteractionResultHolder.success(stack);
	}

}
