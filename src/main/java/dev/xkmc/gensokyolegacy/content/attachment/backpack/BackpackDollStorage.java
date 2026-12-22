package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.content.item.doll.DollItem;
import net.minecraft.world.item.ItemStack;

/**
 * Doll section facade: one doll item per slot, never affected by the stacking upgrade, and only
 * accessible while the doll upgrade is installed.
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

}
