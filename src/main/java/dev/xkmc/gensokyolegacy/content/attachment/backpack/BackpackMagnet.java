package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackUpgradeData;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Kappa magnet pickup: the upgrade list gives 8 blocks for the first magnet and 4 more for each up
 * to 24, and pulls dropped items into open storage each tick for worn or placed backpacks.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public final class BackpackMagnet {

	public static final int MAX_MAGNETS = 5;
	private static final double[] RANGE = {8, 12, 16, 20, 24};
	private static final String RETRY_KEY = "gensokyolegacy:magnet_retry";
	private static final int RETRY_DELAY = 20;

	private BackpackMagnet() {
	}

	public static int count(List<ItemStack> upgrades) {
		int count = 0;
		for (int i = 0; i < Math.min(BackpackUpgradeData.SIZE, upgrades.size()); i++) {
			ItemStack stack = upgrades.get(i);
			if (stack.is(GLItems.KAPPA_MAGNET.get())) count += stack.getCount();
		}
		return Math.min(count, MAX_MAGNETS);
	}

	public static double range(List<ItemStack> upgrades) {
		int count = count(upgrades);
		return count == 0 ? 0 : RANGE[count - 1];
	}

	/**
	 * Item-tick entry for a worn backpack. Each stack scans with its own magnets, so a copied alias
	 * may cover a different range even though both write into the same shared storage.
	 */
	public static void tickWorn(ServerPlayer player, ItemStack backpack) {
		if (!(player.level() instanceof ServerLevel level)) return;
		MinecraftServer server = level.getServer();
		UUID id = GLBackpacks.getUuid(backpack);
		if (server == null || id == null) return;
		tick(level, player.position(), GLBackpacks.getUpgrades(backpack).active(),
				BackpackStorage.resolve(server, id));
	}

	public static void tick(ServerLevel level, Vec3 center, List<ItemStack> upgrades, BackpackStorage storage) {
		double range = range(upgrades);
		if (range <= 0) return;
		double sq = range * range;
		AABB box = AABB.ofSize(center, range * 2, range * 2, range * 2);
		long now = level.getGameTime();
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box,
				e -> !e.isRemoved() && GLBackpacks.isValidContent(e.getItem())
						&& e.position().distanceToSqr(center) <= sq && e.getPersistentData().getLong(RETRY_KEY) <= now)) {
			ItemStack stack = item.getItem();
			ItemStack remain = storage.insertOpen(stack, BackpackStacking.hasUpgrade(storage));
			if (remain.isEmpty()) {
				item.discard();
				continue;
			}
			item.getPersistentData().putLong(RETRY_KEY, now + RETRY_DELAY);
			if (remain.getCount() != stack.getCount()) item.setItem(remain);
		}
	}

}
