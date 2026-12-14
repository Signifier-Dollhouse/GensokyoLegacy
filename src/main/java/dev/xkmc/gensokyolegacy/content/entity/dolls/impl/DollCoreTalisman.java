package dev.xkmc.gensokyolegacy.content.entity.dolls.impl;

import dev.xkmc.gensokyolegacy.content.attachment.doll.MutableDollInventory;
import dev.xkmc.gensokyolegacy.content.item.doll.DollSlot;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.FoldedPaperTalisman;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.GLTalismans;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.TalismanCurioItem;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.TalismanHolder;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.TalismanPaperItem;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;

/**
 * The core slot's folded talisman: a talisman a doll <b>wears</b> rather than an order it follows,
 * reaching Curios' passive tick and damage hooks through {@link TalismanCurioItem}'s discovery and
 * acting only on the doll itself — the opposite of a heal talisman in a hand (loadout.md §6).
 */
public interface DollCoreTalisman extends DollLoadout, TalismanHolder {

	@Override
	default List<ItemStack> talismanStacks() {
		ItemStack core = asDoll().ledgerStack(DollSlot.CORE);
		return core.isEmpty() ? List.of() : List.of(core);
	}

	/**
	 * Server tick: one activation sweep, then a mirror refresh if the paper spent a use. The last
	 * use is replaced from the owner's backpack, or emptied so an idle doll syncs nothing.
	 */
	default void tickCoreTalisman() {
		MutableDollInventory inv = asDoll().loadout();
		ItemStack live = inv.get(DollSlot.CORE);
		if (live.isEmpty()) return;
		TalismanPaperItem paper = FoldedPaperTalisman.paper(live);
		Integer before = GLTalismans.DC_TALISMAN_DURABILITY.get(live);
		TalismanCurioItem.tickExtraTalismans(asDoll());
		if (live.isEmpty()) {
			inv.set(DollSlot.CORE, paper == null ? ItemStack.EMPTY : DollSupplies.refillTalisman(asDoll(), paper));
		} else if (Objects.equals(before, GLTalismans.DC_TALISMAN_DURABILITY.get(live))) return;
		asDoll().syncLoadoutMirror();
	}

	/**
	 * A damage hook spent a use, so ledger and client mirror have parted company. A slot emptied
	 * by its last use still names its paper, so it is refilled from the backpack or cleared.
	 */
	@Override
	default void onTalismansSpent() {
		MutableDollInventory inv = asDoll().loadout();
		ItemStack live = inv.get(DollSlot.CORE);
		if (live.isEmpty()) {
			TalismanPaperItem paper = FoldedPaperTalisman.paper(live);
			inv.set(DollSlot.CORE, paper == null ? ItemStack.EMPTY : DollSupplies.refillTalisman(asDoll(), paper));
		}
		asDoll().syncLoadoutMirror();
	}

}
