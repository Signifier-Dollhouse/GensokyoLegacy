package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Kappa magnet pickup: the shared upgrade slots give 8 blocks for the first magnet and 4 more for
 * each up to 24, and pull dropped items into open storage each tick for worn or placed backpacks.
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

	public static int count(BackpackStorage storage) {
		return Math.min(BackpackUpgrades.count(storage, GLItems.KAPPA_MAGNET.get()), MAX_MAGNETS);
	}

	public static double range(BackpackStorage storage) {
		int count = count(storage);
		return count == 0 ? 0 : RANGE[count - 1];
	}

	/**
	 * Item-tick entry for a worn backpack. Every worn handle uses the same shared upgrade list.
	 */
	public static void tickWorn(ServerPlayer player, ItemStack backpack) {
		if (!(player.level() instanceof ServerLevel level)) return;
		MinecraftServer server = level.getServer();
		UUID id = GLBackpacks.getUuid(backpack);
		if (server == null || id == null) return;
		tick(level, player.position(), BackpackStorage.resolve(server, id));
	}

	public static void tick(ServerLevel level, Vec3 center, BackpackStorage storage) {
		double range = range(storage);
		if (range <= 0) return;
		double sq = range * range;
		AABB box = AABB.ofSize(center, range * 2, range * 2, range * 2);
		long now = level.getGameTime();
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box,
				e -> !e.isRemoved() && GLBackpacks.isValidContent(e.getItem())
						&& e.position().distanceToSqr(center) <= sq && e.getPersistentData().getLong(RETRY_KEY) <= now)) {
			ItemStack stack = item.getItem();
			ItemStack remain = new BackpackOpenStorage(storage).insertAnywhere(stack);
			if (remain.isEmpty()) {
				item.discard();
				continue;
			}
			item.getPersistentData().putLong(RETRY_KEY, now + RETRY_DELAY);
			if (remain.getCount() != stack.getCount()) item.setItem(remain);
		}
	}

}
