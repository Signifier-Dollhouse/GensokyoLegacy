package dev.xkmc.gensokyolegacy.content.entity.dolls.impl;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackAccess;
import dev.xkmc.gensokyolegacy.content.entity.dolls.DollEntity;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.FoldedPaperTalisman;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.TalismanPaperItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Supply lines from the owner's carried backpack to a doll: a held consumable spends the backpack
 * stock before the loadout, and a spent folded talisman is replaced from a matching paper.
 *
 * @see "doc/design/doll/loadout.md"
 */
public final class DollSupplies {

	private DollSupplies() {
	}

	/**
	 * Spends one unit of {@code template} from the owner's backpack, leaving the doll's loadout
	 * untouched; false when the backpack has none, so the caller falls back to the loadout.
	 */
	public static boolean spend(DollEntity doll, ItemStack template) {
		ServerPlayer owner = owner(doll);
		if (owner == null || template.isEmpty()) return false;
		return !BackpackAccess.takeConsumable(owner,
				s -> ItemStack.isSameItemSameComponents(s, template)).isEmpty();
	}

	/**
	 * Folds a fresh paper of the same talisman kind into the folded item a spent slot should hold.
	 */
	public static ItemStack refillTalisman(DollEntity doll, TalismanPaperItem paper) {
		ServerPlayer owner = owner(doll);
		if (owner == null) return ItemStack.EMPTY;
		ItemStack taken = BackpackAccess.takeConsumable(owner, s -> s.getItem() == paper);
		return taken.isEmpty() ? ItemStack.EMPTY : FoldedPaperTalisman.fold(taken);
	}

	@Nullable
	private static ServerPlayer owner(DollEntity doll) {
		return doll.getOwner() instanceof ServerPlayer sp ? sp : null;
	}

}
