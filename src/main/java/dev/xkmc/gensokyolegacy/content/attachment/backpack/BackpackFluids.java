package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.compat.curios.CuriosManager;
import dev.xkmc.gensokyolegacy.content.item.backpack.AbstractBackpackItem;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fluid tanks occupy the nine shared-upgrade slots. One tank holds one fluid, and two tanks of one
 * backpack never hold the same fluid: a fill prefers a tank already holding it and only uses an
 * empty one when no other tank of that backpack does. A fluid stacking upgrade doubles every tank.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public final class BackpackFluids {

	public static final int BUCKET = 1000;
	public static final int TANK_CAPACITY = 64000;
	private static final int MAX_DOUBLING = 12;

	private BackpackFluids() {
	}

	/**
	 * One worn handle's tank at one tank index. Tanks are numbered left to right on the open page,
	 * independent of where the upgrade items sit; aliases on one UUID share the storage.
	 */
	public record Tank(ItemStack handle, BackpackStorage storage, int index) {

		public int capacity() {
			return BackpackFluids.capacity(storage, index);
		}

		public FluidStack fluid() {
			return storage.getTank(index);
		}

		public BackpackTankHandler handler() {
			return new BackpackTankHandler(storage, index, this::capacity);
		}

	}

	public static boolean hasUpgrade(BackpackStorage storage) {
		return storage != null && hasUpgrade(storage.getUpgrades());
	}

	public static boolean hasUpgrade(List<ItemStack> upgrades) {
		for (ItemStack stack : upgrades) {
			if (stack.is(GLItems.FLUID_TANK.get())) return true;
		}
		return false;
	}

	/**
	 * One tank per fluid tank upgrade item, numbered left to right rather than by upgrade slot.
	 */
	public static int tankCount(BackpackStorage storage) {
		if (storage == null) return 0;
		int count = 0;
		for (ItemStack stack : storage.getUpgrades()) {
			if (stack.is(GLItems.FLUID_TANK.get())) count += stack.getCount();
		}
		return Math.min(count, BackpackStorage.TANK_SLOTS);
	}

	public static int stackingCount(BackpackStorage storage) {
		int count = 0;
		for (ItemStack stack : storage.getUpgrades()) {
			if (stack.is(GLItems.FLUID_STACKING_UPGRADE.get())) count += stack.getCount();
		}
		return count;
	}

	public static int capacityForCount(int count) {
		return TANK_CAPACITY << Math.min(Math.max(0, count), MAX_DOUBLING);
	}

	/**
	 * The capacity of one numbered tank, zero past the number of installed fluid tank upgrades.
	 */
	public static int capacity(BackpackStorage storage, int index) {
		if (storage == null || index < 0 || index >= tankCount(storage)) return 0;
		return capacityForCount(stackingCount(storage));
	}

	public static int maxCapacity(BackpackStorage storage) {
		return capacityForCount(stackingCount(storage));
	}

	/**
	 * Removing a fluid tank drops the rightmost tanks, so those must be empty. Removing a stacking
	 * upgrade must leave every remaining tank within the smaller cap.
	 */
	public static boolean canRemoveUpgrade(BackpackStorage storage, int index) {
		if (storage == null || index < 0 || index >= BackpackStorage.TANK_SLOTS) return true;
		ItemStack stack = storage.getUpgrade(index);
		if (stack.is(GLItems.FLUID_TANK.get())) {
			int left = Math.max(0, tankCount(storage) - stack.getCount());
			for (int i = left; i < BackpackStorage.TANK_SLOTS; i++) {
				if (!storage.getTank(i).isEmpty()) return false;
			}
		}
		if (stack.is(GLItems.FLUID_STACKING_UPGRADE.get())) {
			int count = Math.max(0, stackingCount(storage) - stack.getCount());
			int cap = capacityForCount(count);
			for (int i = 0; i < BackpackStorage.TANK_SLOTS; i++) {
				if (storage.getTank(i).getAmount() > cap) return false;
			}
		}
		return true;
	}

	public static List<Tank> worn(ServerPlayer player) {
		Map<String, Tank> map = new LinkedHashMap<>();
		add(map, player, player.getItemBySlot(EquipmentSlot.CHEST));
		for (ItemStack stack : CuriosManager.findCurios(player, s -> s.getItem() instanceof AbstractBackpackItem)) {
			add(map, player, stack);
		}
		return new ArrayList<>(map.values());
	}

	private static void add(Map<String, Tank> map, ServerPlayer player, ItemStack stack) {
		if (!(stack.getItem() instanceof AbstractBackpackItem) || player.server == null) return;
		UUID id = GLBackpacks.getUuid(stack);
		if (id == null) return;
		BackpackStorage storage = BackpackStorage.resolve(player.server, id);
		for (int i = 0; i < tankCount(storage); i++) {
			map.putIfAbsent(id + ":" + i, new Tank(stack, storage, i));
		}
	}

	private static boolean holds(Tank tank, FluidStack fluid) {
		FluidStack cur = tank.fluid();
		return !cur.isEmpty() && FluidStack.isSameFluidSameComponents(cur, fluid);
	}

	/**
	 * The tank already holding this fluid comes first; an empty slot is only used when no other tank
	 * of that backpack holds it.
	 */
	public static Tank forFill(List<Tank> tanks, FluidStack fluid) {
		for (Tank tank : tanks) {
			if (holds(tank, fluid) && tank.fluid().getAmount() < tank.capacity()) return tank;
		}
		for (Tank tank : tanks) {
			if (!tank.fluid().isEmpty() || tank.capacity() <= 0) continue;
			FluidStack lock = tank.storage.getTankLock(tank.index);
			if (!lock.isEmpty() && !FluidStack.isSameFluidSameComponents(lock, fluid)) continue;
			boolean used = false;
			for (Tank other : tanks) {
				if (other.storage == tank.storage && holds(other, fluid)) used = true;
			}
			if (!used) return tank;
		}
		return null;
	}

	public static int fill(Tank tank, FluidStack fluid, boolean simulate) {
		FluidStack lock = tank.storage.getTankLock(tank.index);
		if (!lock.isEmpty() && !FluidStack.isSameFluidSameComponents(lock, fluid)) return 0;
		FluidStack cur = tank.fluid();
		if (!cur.isEmpty() && !FluidStack.isSameFluidSameComponents(cur, fluid)) return 0;
		int amount = Math.min(fluid.getAmount(), tank.capacity() - cur.getAmount());
		if (amount <= 0) return 0;
		if (!simulate) {
			FluidStack next = cur.isEmpty() ? fluid.copyWithAmount(amount) : cur.copyWithAmount(cur.getAmount() + amount);
			tank.storage.setTank(tank.index, next);
		}
		return amount;
	}

	/**
	 * The selected index (from the hose component) wins when it has fluid; otherwise the first
	 * non-empty tank serves the hose.
	 */
	public static Tank forDrain(List<Tank> tanks, int selected) {
		if (selected >= 0) {
			for (Tank tank : tanks) {
				if (tank.index == selected && !tank.fluid().isEmpty()) return tank;
			}
		}
		for (Tank tank : tanks) {
			if (!tank.fluid().isEmpty()) return tank;
		}
		return null;
	}

	public static FluidStack drain(Tank tank, int amount, boolean simulate) {
		FluidStack cur = tank.fluid();
		int n = Math.min(amount, cur.getAmount());
		if (n <= 0) return FluidStack.EMPTY;
		if (!simulate) {
			tank.storage.setTank(tank.index, cur.getAmount() <= n
					? FluidStack.EMPTY : cur.copyWithAmount(cur.getAmount() - n));
		}
		return cur.copyWithAmount(n);
	}

	/**
	 * One millibucket of water puts out the wearer's fire, whichever tank this backpack holds it in.
	 */
	public static void tickWorn(ServerPlayer player, ItemStack backpack) {
		if (!player.isOnFire() || player.server == null) return;
		UUID id = GLBackpacks.getUuid(backpack);
		if (id == null) return;
		BackpackStorage storage = BackpackStorage.resolve(player.server, id);
		if (!drainMatching(storage, FluidTags.WATER)) return;
		player.setRemainingFireTicks(0);
	}

	/**
	 * Lava counts as dragonfly fuel only when no item fuel was put in the reserved row: 20 ticks
	 * per millibucket.
	 */
	public static boolean takeLava(BackpackStorage storage) {
		return drainMatching(storage, FluidTags.LAVA);
	}

	private static boolean drainMatching(BackpackStorage storage, TagKey<Fluid> tag) {
		for (int i = 0; i < tankCount(storage); i++) {
			FluidStack fluid = storage.getTank(i);
			if (fluid.isEmpty() || !fluid.is(tag)) continue;
			storage.setTank(i, fluid.getAmount() <= 1 ? FluidStack.EMPTY : fluid.copyWithAmount(fluid.getAmount() - 1));
			return true;
		}
		return false;
	}

}
