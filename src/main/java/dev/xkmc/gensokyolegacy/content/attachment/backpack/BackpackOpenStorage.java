package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Open storage facade: the rightmost columns are reserved for installed fluid tanks and the bottom
 * two rows of the first four columns are reserved while the doll upgrade is installed. Automation
 * and the magnet share the same enabled-slot rule, and installing an upgrade relocates items out of
 * newly disabled slots.
 */
public class BackpackOpenStorage extends BackpackSectionStorage {

	public static final int COLUMNS = 8;
	public static final int ROWS = BackpackSection.OPEN.size / COLUMNS;
	public static final int DOLL_COLUMNS = 4;
	public static final int DOLL_ROWS = BackpackSection.DOLL.size / DOLL_COLUMNS;

	public BackpackOpenStorage(BackpackStorage storage) {
		super(storage, BackpackSection.OPEN);
	}

	public static int columns(int tankCount) {
		return COLUMNS - Math.max(0, Math.min(COLUMNS, tankCount));
	}

	public static boolean columnEnabled(int column, int tankCount) {
		return column >= 0 && column < columns(tankCount);
	}

	public static boolean dollBlocked(int slot, boolean dollUpgrade) {
		if (!dollUpgrade || slot < 0 || slot >= BackpackSection.OPEN.size) return false;
		int col = slot % COLUMNS;
		int row = slot / COLUMNS;
		return col < DOLL_COLUMNS && row >= ROWS - DOLL_ROWS;
	}

	public static boolean enabled(int slot, int tankCount, boolean dollUpgrade) {
		if (slot < 0 || slot >= BackpackSection.OPEN.size) return false;
		return columnEnabled(slot % COLUMNS, tankCount) && !dollBlocked(slot, dollUpgrade);
	}

	public int columns() {
		return columns(BackpackUpgrades.tankCount(storage));
	}

	public boolean enabled(int slot) {
		return enabled(slot, BackpackUpgrades.tankCount(storage), BackpackUpgrades.hasDollUpgrade(storage));
	}

	@Override
	protected boolean accessible(int index) {
		return super.accessible(index) && enabled(index);
	}

	@Override
	protected boolean accepts(int index, ItemStack stack) {
		return GLBackpacks.isValidContent(stack);
	}

	@Override
	public ItemStack extract(int index, int amount, boolean simulate) {
		if (amount <= 0 || !accessible(index)) return ItemStack.EMPTY;
		ItemStack cur = raw(index);
		if (cur.isEmpty()) return ItemStack.EMPTY;
		int n = Math.min(amount, cur.getCount());
		// an oversized stack leaves the backpack at the item's own limit, like a manual take
		n = Math.min(n, BackpackStacking.slotLimit(cur, false));
		ItemStack ans = cur.copyWithCount(n);
		if (!simulate) {
			ItemStack remain = cur.copy();
			remain.shrink(n);
			rawSet(index, remain);
		}
		return ans;
	}

	/**
	 * Merges an item pickup into the enabled open columns; returns the remainder without mutating
	 * the input stack.
	 */
	public ItemStack insertAnywhere(ItemStack stack) {
		if (stack == null || stack.isEmpty() || !GLBackpacks.isValidContent(stack)) return stack;
		ItemStack remain = stack.copy();
		int limit = slotLimit(remain);
		for (int i = 0; i < size() && !remain.isEmpty(); i++) {
			if (!enabled(i)) continue;
			ItemStack cur = raw(i);
			if (cur.isEmpty()) {
				int n = Math.min(limit, remain.getCount());
				rawSet(i, remain.copyWithCount(n));
				remain.shrink(n);
			} else if (ItemStack.isSameItemSameComponents(cur, remain)) {
				int room = limit - cur.getCount();
				if (room <= 0) continue;
				int n = Math.min(room, remain.getCount());
				rawSet(i, cur.copyWithCount(cur.getCount() + n));
				remain.shrink(n);
			}
		}
		return remain;
	}

	/**
	 * Items in disabled slots merge into the still-enabled slots; anything that does not fit goes
	 * back to the player or onto the ground.
	 */
	public void relocateDisabledColumns(@Nullable Player player) {
		if (player == null) return;
		boolean stackAll = hasStacking();
		for (int i = 0; i < size(); i++) {
			if (enabled(i)) continue;
			ItemStack raw = raw(i);
			if (raw.isEmpty()) continue;
			ItemStack left = raw.copy();
			int limit = BackpackStacking.slotLimit(left, stackAll);
			for (int j = 0; j < size() && !left.isEmpty(); j++) {
				if (!enabled(j)) continue;
				ItemStack cur = raw(j);
				if (cur.isEmpty()) {
					int n = Math.min(limit, left.getCount());
					rawSet(j, left.copyWithCount(n));
					left.shrink(n);
				} else if (ItemStack.isSameItemSameComponents(cur, left)) {
					int n = Math.min(limit - cur.getCount(), left.getCount());
					if (n > 0) {
						rawSet(j, cur.copyWithCount(cur.getCount() + n));
						left.shrink(n);
					}
				}
			}
			if (!left.isEmpty() && !player.getInventory().add(left.copy())) player.drop(left.copy(), false);
			rawSet(i, ItemStack.EMPTY);
		}
	}

}
