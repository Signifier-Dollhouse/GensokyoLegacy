package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.content.item.backpack.NitoriBackpackItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Server-only view over the backpacks a player carries. Doll, consumable and ammo lookups reach
 * these sections before the player inventory; storage is never readable on the client.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public final class BackpackAccess {

	private BackpackAccess() {
	}

	/**
	 * Carried backpacks, one per UUID: aliases of one storage must not be searched twice.
	 */
	public static List<BackpackStorage> carried(ServerPlayer player) {
		Map<UUID, BackpackStorage> ans = new LinkedHashMap<>();
		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!(stack.getItem() instanceof NitoriBackpackItem)) continue;
			UUID id = GLBackpacks.getUuid(stack);
			if (id != null) ans.computeIfAbsent(id, k -> BackpackStorage.resolve(player.server, k));
		}
		return new ArrayList<>(ans.values());
	}

	public static boolean hasDollSpace(ServerPlayer player) {
		for (BackpackStorage st : carried(player)) {
			for (int i = 0; i < BackpackSection.DOLL.size; i++) {
				if (st.get(BackpackSection.DOLL, i).isEmpty()) return true;
			}
		}
		return false;
	}

	/**
	 * Puts a doll item in the first free doll slot. Doll items are unstackable, so a free slot is
	 * the only place it fits.
	 */
	public static boolean insertDoll(ServerPlayer player, ItemStack stack) {
		for (BackpackStorage st : carried(player)) {
			for (int i = 0; i < BackpackSection.DOLL.size; i++) {
				if (!st.get(BackpackSection.DOLL, i).isEmpty()) continue;
				st.set(BackpackSection.DOLL, i, stack.copy());
				return true;
			}
		}
		return false;
	}

	/**
	 * Takes one matching unit from the consumable section. Locks are insertion rules only, so
	 * reserved slots are drained like any other.
	 */
	public static ItemStack takeConsumable(ServerPlayer player, Predicate<ItemStack> match) {
		for (BackpackStorage st : carried(player)) {
			for (int i = 0; i < BackpackSection.CONSUMABLE.size; i++) {
				ItemStack cur = st.get(BackpackSection.CONSUMABLE, i);
				if (cur.isEmpty() || !match.test(cur)) continue;
				ItemStack ans = cur.copyWithCount(1);
				cur.shrink(1);
				st.set(BackpackSection.CONSUMABLE, i, cur.isEmpty() ? ItemStack.EMPTY : cur);
				return ans;
			}
		}
		return ItemStack.EMPTY;
	}

	/**
	 * The live consumable stack a projectile search may use. It is handed over uncopied because the
	 * weapon splits it in place when it draws; the slot is dirtied first so the shrink saves.
	 */
	public static ItemStack findConsumable(ServerPlayer player, Predicate<ItemStack> match) {
		for (BackpackStorage st : carried(player)) {
			for (int i = 0; i < BackpackSection.CONSUMABLE.size; i++) {
				ItemStack cur = st.get(BackpackSection.CONSUMABLE, i);
				if (cur.isEmpty() || !match.test(cur)) continue;
				st.set(BackpackSection.CONSUMABLE, i, cur);
				return cur;
			}
		}
		return ItemStack.EMPTY;
	}

}
