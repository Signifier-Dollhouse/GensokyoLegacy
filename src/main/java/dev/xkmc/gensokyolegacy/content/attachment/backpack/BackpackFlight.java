package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.compat.curios.CuriosManager;
import dev.xkmc.gensokyolegacy.content.item.backpack.AbstractBackpackItem;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * Reads the iron dragonfly from the shared upgrade slots and runs its per-handle fuel economy. 1.21
 * gates flight with an item attribute modifier; this branch keeps the server-side {@code mayfly} flag
 * in sync instead.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public final class BackpackFlight {

	private static final String FLIGHT_KEY = "gensokyolegacy:dragonfly_flight";

	private BackpackFlight() {
	}

	/**
	 * Either worn slot counts. The render layer uses the same marker read on the client.
	 */
	public static boolean hasDragonfly(LivingEntity entity) {
		ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
		if (hasUpgrade(chest)) return true;
		for (ItemStack stack : CuriosManager.findCurios(entity, s -> s.getItem() instanceof AbstractBackpackItem)) {
			if (hasUpgrade(stack)) return true;
		}
		return false;
	}

	public static boolean hasDragonfly(BackpackStorage storage) {
		return BackpackUpgrades.count(storage, GLItems.IRON_DRAGONFLY.get()) > 0;
	}

	/**
	 * Client-visible marker kept on the handle by {@link #tickWorn}; shared upgrades live server-side.
	 */
	public static boolean hasUpgrade(ItemStack backpack) {
		return GLBackpacks.hasFlightMarker(backpack);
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
	 * Worn item-tick entry. Drains one tick per tick while flying; with no power it refuels from the
	 * dragonfly's reserved open slot, then a burnable lock target of that slot, then tank lava.
	 * Refuelling is not gated on flying, so adding fuel while grounded restores the flight modifier.
	 * Power travels with each handle; two worn aliases tick and refuel independently, consuming one
	 * unit from the shared storage per handle.
	 */
	public static void tickWorn(ServerPlayer player, ItemStack backpack) {
		UUID id = GLBackpacks.getUuid(backpack);
		if (id == null || player.server == null) {
			GLBackpacks.clearFlightMarker(backpack);
			return;
		}
		BackpackStorage storage = BackpackStorage.resolve(player.server, id);
		if (!hasDragonfly(storage)) {
			GLBackpacks.clearFlightMarker(backpack);
			return;
		}
		GLBackpacks.ensureFlightMarker(backpack);
		long power = GLBackpacks.getPower(backpack);
		boolean flying = player.getAbilities().flying;
		if (power > 1 && flying) {
			GLBackpacks.setPower(backpack, power - 1);
			return;
		}
		if (power > 0 && !flying) return;
		long gain = takeFuel(storage);
		if (gain > 0) {
			GLBackpacks.setPower(backpack, gain);
			return;
		}
		if (BackpackFluids.takeLava(storage)) {
			GLBackpacks.setPower(backpack, 20);
			return;
		}
		if (power > 0) GLBackpacks.setPower(backpack, 0);
	}

	/**
	 * Priority: each dragonfly's own reserved slot, then burnable items matching one of those slots'
	 * lock targets. Lava is handled by the caller after both item stages.
	 */
	private static long takeFuel(BackpackStorage storage) {
		BackpackOpenStorage open = new BackpackOpenStorage(storage);
		for (int i = 0; i < BackpackUpgrades.SIZE; i++) {
			int slot = reservedSlot(storage, open, i);
			if (slot < 0) continue;
			long gain = burn(open.get(slot));
			if (gain <= 0) continue;
			open.takeOne(slot);
			return gain;
		}
		for (int i = 0; i < BackpackUpgrades.SIZE; i++) {
			int slot = reservedSlot(storage, open, i);
			if (slot < 0) continue;
			ItemStack target = open.lockTarget(slot);
			if (burn(target) <= 0) continue;
			ItemStack taken = open.takeMatching(s -> ItemStack.isSameItemSameTags(s, target));
			if (!taken.isEmpty()) return burn(taken);
		}
		return 0;
	}

	private static int reservedSlot(BackpackStorage storage, BackpackOpenStorage open, int upgradeIndex) {
		int slot = BackpackUpgrades.appointedSlot(upgradeIndex, storage.rawUpgrade(upgradeIndex));
		return slot >= 0 && open.enabled(slot) ? slot : -1;
	}

	private static long burn(ItemStack stack) {
		if (stack.isEmpty()) return 0;
		int burn = stack.getBurnTime(null);
		if (burn <= 0) return 0;
		return Math.max(1, Math.round(burn * GLModConfig.SERVER.dragonflyPowerFactor.get()));
	}

}
