package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.compat.curios.CuriosManager;
import dev.xkmc.gensokyolegacy.content.item.backpack.AbstractBackpackItem;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackUpgradeData;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Reads the iron dragonfly out of a worn backpack, runs its fuel economy, and keeps the 1.20.1
 * flight ability in sync. 1.21 gates flight with an attribute modifier; this branch owns the
 * {@code mayfly} flag on the server instead.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public final class BackpackFlight {

	private static final String FLIGHT_KEY = "gensokyolegacy:dragonfly_flight";

	private BackpackFlight() {
	}

	/**
	 * Either worn slot counts. The render layer uses the same read on the client.
	 */
	public static boolean hasDragonfly(LivingEntity entity) {
		ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
		if (chest.getItem() instanceof AbstractBackpackItem && hasUpgrade(chest)) return true;
		for (ItemStack stack : CuriosManager.findCurios(entity, s -> s.getItem() instanceof AbstractBackpackItem)) {
			if (hasUpgrade(stack)) return true;
		}
		return false;
	}

	public static boolean hasUpgrade(ItemStack backpack) {
		return index(GLBackpacks.getUpgrades(backpack)) >= 0;
	}

	private static boolean hasPower(ItemStack backpack) {
		return backpack.getItem() instanceof AbstractBackpackItem && hasUpgrade(backpack)
				&& GLBackpacks.getPower(backpack) > 0;
	}

	public static boolean hasDragonflyPower(LivingEntity entity) {
		if (hasPower(entity.getItemBySlot(EquipmentSlot.CHEST))) return true;
		for (ItemStack stack : CuriosManager.findCurios(entity, s -> s.getItem() instanceof AbstractBackpackItem)) {
			if (hasPower(stack)) return true;
		}
		return false;
	}

	private static int index(BackpackUpgradeData data) {
		for (int i = 0; i < BackpackUpgradeData.SIZE; i++) {
			ItemStack stack = i < data.active().size() ? data.active().get(i) : ItemStack.EMPTY;
			if (stack.is(GLItems.IRON_DRAGONFLY.get())) return i;
		}
		return -1;
	}

	/**
	 * Worn item-tick entry. Drains one tick per tick while flying; with no power it refuels from the
	 * matching reserved slot, drawing from the shared consumable section first when it holds the same item.
	 * Refuelling is not gated on flying, so adding fuel while grounded restores the flight modifier.
	 */
	public static void tickWorn(ServerPlayer player, ItemStack backpack) {
		BackpackUpgradeData data = GLBackpacks.getUpgrades(backpack);
		boolean present = index(data) >= 0;
		if (!present) return;
		long power = GLBackpacks.getPower(backpack);
		boolean flying = player.getAbilities().flying;
		if (power > 1 && flying) {
			GLBackpacks.setPower(backpack, power - 1);
			return;
		}
		if (power > 0 && !flying) return;
		UUID id = GLBackpacks.getUuid(backpack);
		if (id == null || player.server == null) return;
		BackpackStorage storage = BackpackStorage.resolve(player.server, id);
		List<ItemStack> reserved = new ArrayList<>(data.reserved());
		while (reserved.size() < BackpackUpgradeData.SIZE) reserved.add(ItemStack.EMPTY);
		for (int i = 0; i < BackpackUpgradeData.SIZE; i++) {
			ItemStack up = i < data.active().size() ? data.active().get(i) : ItemStack.EMPTY;
			if (!up.is(GLItems.IRON_DRAGONFLY.get())) continue;
			ItemStack fuel = reserved.get(i);
			if (fuel.isEmpty()) continue;
			int burn = fuel.getBurnTime(null);
			if (burn <= 0) continue;
			if (!takeFromConsumable(storage, fuel.getItem())) {
				ItemStack left = fuel.copy();
				left.shrink(1);
				reserved.set(i, left.isEmpty() ? ItemStack.EMPTY : left);
			}
			long gain = Math.max(1, Math.round(burn * GLModConfig.SERVER.dragonflyPowerFactor.get()));
			GLBackpacks.setUpgrades(backpack, new BackpackUpgradeData(data.active(), reserved));
			GLBackpacks.setPower(backpack, gain);
			return;
		}
		if (power > 0) GLBackpacks.setPower(backpack, 0);
	}

	/**
	 * Server tick enforcement, independent of the worn item still ticking. Only a grant this mod
	 * made is revoked, so creative/spectator and other mods' flight survive a backpack change.
	 */
	public static void tickPlayer(ServerPlayer player) {
		if (player.isCreative() || player.isSpectator()) {
			player.getPersistentData().remove(FLIGHT_KEY);
			return;
		}
		Abilities abilities = player.getAbilities();
		if (hasDragonflyPower(player)) {
			if (!abilities.mayfly) {
				abilities.mayfly = true;
				player.getPersistentData().putBoolean(FLIGHT_KEY, true);
				player.onUpdateAbilities();
			}
			return;
		}
		if (!player.getPersistentData().getBoolean(FLIGHT_KEY)) return;
		player.getPersistentData().remove(FLIGHT_KEY);
		boolean changed = false;
		if (abilities.mayfly) {
			abilities.mayfly = false;
			changed = true;
		}
		if (abilities.flying) {
			abilities.flying = false;
			changed = true;
		}
		if (changed) player.onUpdateAbilities();
	}

	/**
	 * One unit of the same item from the first matching consumable slot, before the reserved fuel stack.
	 */
	private static boolean takeFromConsumable(BackpackStorage storage, Item fuel) {
		for (int i = 0; i < BackpackSection.CONSUMABLE.size; i++) {
			ItemStack cur = storage.get(BackpackSection.CONSUMABLE, i);
			if (cur.isEmpty() || !cur.is(fuel)) continue;
			ItemStack left = cur.copy();
			left.shrink(1);
			storage.set(BackpackSection.CONSUMABLE, i, left.isEmpty() ? ItemStack.EMPTY : left);
			return true;
		}
		return false;
	}

}
