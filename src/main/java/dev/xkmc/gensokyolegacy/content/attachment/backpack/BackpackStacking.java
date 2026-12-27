package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Stacking upgrade: open and secured slots hold 64 of anything, but taking a stack out still splits
 * at the item's own limit. This is a shared upgrade in {@link BackpackStorage}, read on
 * every access so installing it with the menu open takes effect at once.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public final class BackpackStacking {

	private BackpackStacking() {
	}

	public static boolean hasUpgrade(BackpackStorage storage) {
		return BackpackUpgrades.hasStacking(storage);
	}

	public static boolean hasUpgrade(List<ItemStack> upgrades) {
		for (ItemStack stack : upgrades) {
			if (stack.is(GLBackpacks.STACKING_UPGRADE.get())) return true;
		}
		return false;
	}

	/**
	 * How many units of one item a backpack slot accepts. Vanilla items keep their own limit; the
	 * upgrade lets even ender pearls reach 64.
	 */
	public static int slotLimit(ItemStack stack, boolean stacking) {
		if (stack.isEmpty()) return 0;
		return stacking ? 64 : Math.min(64, stack.getMaxStackSize());
	}

}
