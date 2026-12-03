package dev.xkmc.gensokyolegacy.event;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;

import java.util.List;

/**
 * Turns every catch of the night sparrow's rod into a fish.
 *
 * @see "doc/design/item/mystia_fishing_rod.md"
 */
@EventBusSubscriber(modid = GensokyoLegacy.MODID)
public class FishingEventHandlers {

	private static final int REROLLS = 5;

	@SubscribeEvent
	public static void onItemFished(ItemFishedEvent event) {
		if (event.isCanceled()) return;
		FishingHook hook = event.getHookEntity();
		if (!(hook.getPlayerOwner() instanceof ServerPlayer player)) return;
		if (!(hook.level() instanceof ServerLevel level)) return;
		ItemStack rod = findRod(player);
		if (rod.isEmpty()) return;
		if (hasValid(event.getDrops())) return;

		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, hook.position())
				.withParameter(LootContextParams.TOOL, rod)
				.withParameter(LootContextParams.THIS_ENTITY, hook)
				.withParameter(LootContextParams.ATTACKING_ENTITY, player)
				.withLuck(Math.max(0, EnchantmentHelper.getFishingLuckBonus(level, rod, player)) + player.getLuck())
				.create(LootContextParamSets.FISHING);

		var registries = level.getServer().reloadableRegistries();
		LootTable fishing = registries.getLootTable(BuiltInLootTables.FISHING);
		List<ItemStack> drops = List.of();
		for (int i = 0; i < REROLLS && !hasValid(drops); i++) {
			drops = fishing.getRandomItems(params);
		}
		if (!hasValid(drops)) {
			drops = registries.getLootTable(BuiltInLootTables.FISHING_FISH).getRandomItems(params);
		}

		// the event only exposes a copy of the drops, so the original catch has to be cancelled
		event.setCanceled(true);
		giveDrops(player, hook, rod, drops);
	}

	private static ItemStack findRod(Player player) {
		if (player.getMainHandItem().is(GLItems.MYSTIA_FISHING_ROD)) return player.getMainHandItem();
		if (player.getOffhandItem().is(GLItems.MYSTIA_FISHING_ROD)) return player.getOffhandItem();
		return ItemStack.EMPTY;
	}

	private static boolean hasValid(List<ItemStack> drops) {
		for (ItemStack stack : drops) {
			if (stack.is(GLTagGen.MYSTIA_FISHING_ROD_VALID)) return true;
		}
		return false;
	}

	private static void giveDrops(ServerPlayer player, FishingHook hook, ItemStack rod, List<ItemStack> drops) {
		ServerLevel level = (ServerLevel) hook.level();
		CriteriaTriggers.FISHING_ROD_HOOKED.trigger(player, rod, hook, drops);
		for (ItemStack stack : drops) {
			ItemEntity entity = new ItemEntity(level, hook.getX(), hook.getY(), hook.getZ(), stack);
			double dx = player.getX() - hook.getX();
			double dy = player.getY() - hook.getY();
			double dz = player.getZ() - hook.getZ();
			double speed = Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08;
			entity.setDeltaMovement(dx * 0.1, dy * 0.1 + speed, dz * 0.1);
			level.addFreshEntity(entity);
			level.addFreshEntity(new ExperienceOrb(level, player.getX(), player.getY() + 0.5,
					player.getZ() + 0.5, hook.getRandom().nextInt(6) + 1));
			if (stack.is(GLTagGen.MYSTIA_FISHING_ROD_VALID)) player.awardStat(Stats.FISH_CAUGHT, 1);
		}
	}

}
