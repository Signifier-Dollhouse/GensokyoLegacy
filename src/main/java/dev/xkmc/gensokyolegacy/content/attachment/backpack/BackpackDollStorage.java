package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.content.item.doll.DollItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Doll section facade: one doll item per slot, never affected by the stacking upgrade, and only
 * accessible while the doll upgrade is installed. Removing the upgrade moves stored dolls to the
 * open cells the overlay covered.
 */
public class BackpackDollStorage extends BackpackSectionStorage {

	public BackpackDollStorage(BackpackStorage storage) {
		super(storage, BackpackSection.DOLL);
	}

	public boolean enabled() {
		return BackpackUpgrades.hasDollUpgrade(storage);
	}

	@Override
	protected boolean accessible(int index) {
		return super.accessible(index) && enabled();
	}

	@Override
	protected boolean stackingApplies() {
		return false;
	}

	@Override
	protected boolean accepts(int index, ItemStack stack) {
		return stack.getItem() instanceof DollItem;
	}

	public boolean hasSpace() {
		if (!enabled()) return false;
		for (int i = 0; i < size(); i++) {
			if (raw(i).isEmpty()) return true;
		}
		return false;
	}

	/**
	 * Puts a doll item in the first free slot; free slots are the only place it fits.
	 */
	public boolean insertDoll(ItemStack stack) {
		if (!enabled() || stack == null || stack.isEmpty() || !accepts(0, stack)) return false;
		for (int i = 0; i < size(); i++) {
			if (!raw(i).isEmpty()) continue;
			rawSet(i, stack.copy());
			return true;
		}
		return false;
	}

	/**
	 * Open slot covered by the doll overlay slot {@code index}; the two grids share column order.
	 */
	public static int openSlot(int index) {
		if (index < 0 || index >= BackpackSection.DOLL.size) return -1;
		int col = index % BackpackOpenStorage.DOLL_COLUMNS;
		int row = index / BackpackOpenStorage.DOLL_COLUMNS;
		return (BackpackOpenStorage.ROWS - BackpackOpenStorage.DOLL_ROWS + row)
				* BackpackOpenStorage.COLUMNS + col;
	}

	/**
	 * Moves stored dolls into open storage when the last doll upgrade is removed: each doll goes to
	 * the open cell it covered, overflow merges into any enabled open slot, then the player or ground.
	 */
	public void relocateToOpen(@Nullable Player player) {
		if (player == null) return;
		BackpackOpenStorage open = new BackpackOpenStorage(storage);
		for (int i = 0; i < size(); i++) {
			ItemStack stack = raw(i);
			if (stack.isEmpty()) continue;
			ItemStack left = stack.copy();
			int slot = openSlot(i);
			if (open.enabled(slot) && open.canInsert(slot, left)) {
				left = open.insert(slot, left, false);
			}
			if (!left.isEmpty()) left = open.insertAnywhere(left);
			if (!left.isEmpty() && !player.getInventory().add(left.copy())) player.drop(left.copy(), false);
			rawSet(i, ItemStack.EMPTY);
		}
	}

}
