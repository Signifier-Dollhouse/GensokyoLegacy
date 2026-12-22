package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.compat.curios.CuriosManager;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.content.item.backpack.NitoriBackpackItem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Server-only view over the backpacks a player wears. Doll, consumable and ammo lookups reach
 * these sections before the player inventory; storage is never readable on the client. Merely
 * carrying a backpack does not expose it — only the chest slot and a Curios slot count.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public final class BackpackAccess {

	private BackpackAccess() {
	}

	/**
	 * Worn backpacks, one per UUID: aliases of one storage must not be searched twice.
	 */
	public static List<BackpackStorage> carried(ServerPlayer player) {
		Map<UUID, BackpackStorage> ans = new LinkedHashMap<>();
		add(ans, player.server, player.getItemBySlot(EquipmentSlot.CHEST));
		for (ItemStack stack : CuriosManager.findCurios(player, s -> s.getItem() instanceof NitoriBackpackItem))
			add(ans, player.server, stack);
		return new ArrayList<>(ans.values());
	}

	private static void add(Map<UUID, BackpackStorage> ans, MinecraftServer server, ItemStack stack) {
		if (!(stack.getItem() instanceof NitoriBackpackItem)) return;
		UUID id = GLBackpacks.getUuid(stack);
		if (id != null) ans.computeIfAbsent(id, k -> BackpackStorage.resolve(server, k));
	}

	public static boolean hasDollSpace(ServerPlayer player) {
		for (BackpackStorage st : carried(player)) {
			if (new BackpackDollStorage(st).hasSpace()) return true;
		}
		return false;
	}

	/**
	 * Puts a doll item in the first free doll slot. Doll items are unstackable, so a free slot is
	 * the only place it fits.
	 */
	public static boolean insertDoll(ServerPlayer player, ItemStack stack) {
		for (BackpackStorage st : carried(player)) {
			if (new BackpackDollStorage(st).insertDoll(stack)) return true;
		}
		return false;
	}

	/**
	 * Takes one matching unit from the consumable section. Locks are insertion rules only, so
	 * reserved slots are drained like any other.
	 */
	public static ItemStack takeConsumable(ServerPlayer player, Predicate<ItemStack> match) {
		for (BackpackStorage st : carried(player)) {
			ItemStack ans = new BackpackConsumableStorage(st).takeMatching(match);
			if (!ans.isEmpty()) return ans;
		}
		return ItemStack.EMPTY;
	}

	/**
	 * The live consumable stack a projectile search may use. It is handed over uncopied because the
	 * weapon splits it in place when it draws; the slot is dirtied first so the shrink saves.
	 */
	public static ItemStack findConsumable(ServerPlayer player, Predicate<ItemStack> match) {
		for (BackpackStorage st : carried(player)) {
			ItemStack ans = new BackpackConsumableStorage(st).findLiveMatching(match);
			if (!ans.isEmpty()) return ans;
		}
		return ItemStack.EMPTY;
	}

}
