package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.compat.curios.CuriosManager;
import dev.xkmc.gensokyolegacy.content.item.backpack.AbstractBackpackItem;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tank storage facade. Up to four installed fluid tank upgrades unlock the four tanks. One tank holds one fluid,
 * and two tanks of one backpack never hold the same fluid: a fill prefers a tank already holding it
 * and only uses an empty one when no other tank of that backpack does. A fluid stacking upgrade
 * doubles every tank.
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
	public static final class Tank {

		private final ItemStack handle;
		private final BackpackStorage storage;
		private final int index;

		private Tank(ItemStack handle, BackpackStorage storage, int index) {
			this.handle = handle;
			this.storage = storage;
			this.index = index;
		}

		public ItemStack handle() {
			return handle;
		}

		public int index() {
			return index;
		}

		public int capacity() {
			return BackpackFluids.capacity(storage, index);
		}

		public FluidStack fluid() {
			return BackpackFluids.fluid(storage, index);
		}

		public BackpackTankHandler handler() {
			return new BackpackTankHandler(storage, index);
		}

	}

	public static boolean hasUpgrade(BackpackStorage storage) {
		return BackpackUpgrades.hasTanks(storage);
	}

	public static int tankCount(BackpackStorage storage) {
		return BackpackUpgrades.tankCount(storage);
	}

	public static int stackingCount(BackpackStorage storage) {
		return BackpackUpgrades.stackingCount(storage);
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
		return storage == null ? 0 : capacityForCount(stackingCount(storage));
	}

	public static FluidStack fluid(BackpackStorage storage, int index) {
		if (storage == null) return FluidStack.EMPTY;
		FluidStack fluid = storage.rawTank(index);
		return fluid.isEmpty() ? FluidStack.EMPTY : fluid.copy();
	}

	public static FluidStack lock(BackpackStorage storage, int index) {
		if (storage == null) return FluidStack.EMPTY;
		FluidStack lock = storage.rawTankLock(index);
		return lock.isEmpty() ? FluidStack.EMPTY : lock.copy();
	}

	/**
	 * Whether two active tanks of one storage would hold the same fluid.
	 */
	public static boolean duplicateFluid(BackpackStorage storage, int except, FluidStack fluid) {
		int count = tankCount(storage);
		for (int i = 0; i < count; i++) {
			if (i == except) continue;
			FluidStack cur = storage.rawTank(i);
			if (!cur.isEmpty() && FluidStack.isSameFluidSameComponents(cur, fluid)) return true;
		}
		return false;
	}

	public static boolean canFill(BackpackStorage storage, int index, FluidStack fluid) {
		if (storage == null || index < 0 || index >= tankCount(storage)) return false;
		if (fluid == null || fluid.isEmpty()) return false;
		FluidStack lock = storage.rawTankLock(index);
		if (!lock.isEmpty() && !FluidStack.isSameFluidSameComponents(lock, fluid)) return false;
		FluidStack cur = storage.rawTank(index);
		if (!cur.isEmpty() && !FluidStack.isSameFluidSameComponents(cur, fluid)) return false;
		return !duplicateFluid(storage, index, fluid);
	}

	public static int fill(BackpackStorage storage, int index, FluidStack fluid, boolean simulate) {
		if (!canFill(storage, index, fluid)) return 0;
		FluidStack cur = storage.rawTank(index);
		int amount = Math.min(fluid.getAmount(), capacity(storage, index) - cur.getAmount());
		if (amount <= 0) return 0;
		if (!simulate) {
			FluidStack next = cur.isEmpty() ? fluid.copyWithAmount(amount)
					: cur.copyWithAmount(cur.getAmount() + amount);
			storage.rawTankSet(index, next);
		}
		return amount;
	}

	public static FluidStack drain(BackpackStorage storage, int index, int amount, boolean simulate) {
		if (storage == null || amount <= 0 || index < 0 || index >= tankCount(storage)) return FluidStack.EMPTY;
		FluidStack cur = storage.rawTank(index);
		if (cur.isEmpty()) return FluidStack.EMPTY;
		int n = Math.min(amount, cur.getAmount());
		if (n <= 0) return FluidStack.EMPTY;
		if (!simulate) {
			storage.rawTankSet(index, cur.getAmount() <= n
					? FluidStack.EMPTY : cur.copyWithAmount(cur.getAmount() - n));
		}
		return cur.copyWithAmount(n);
	}

	public static FluidStack drain(BackpackStorage storage, int index, FluidStack resource, boolean simulate) {
		if (resource == null || resource.isEmpty() || storage == null) return FluidStack.EMPTY;
		FluidStack cur = storage.rawTank(index);
		if (!FluidStack.isSameFluidSameComponents(cur, resource)) return FluidStack.EMPTY;
		return drain(storage, index, Math.min(resource.getAmount(), cur.getAmount()), simulate);
	}

	public static List<Tank> tanks(BackpackStorage storage) {
		int count = tankCount(storage);
		if (count <= 0) return List.of();
		List<Tank> ans = new ArrayList<>(count);
		for (int i = 0; i < count; i++) ans.add(new Tank(ItemStack.EMPTY, storage, i));
		return ans;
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
			FluidStack lock = tank.storage.rawTankLock(tank.index);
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
		return fill(tank.storage, tank.index, fluid, simulate);
	}

	/**
	 * Whether the selected index (from the hose component) wins when it has fluid; otherwise the
	 * first non-empty tank serves the hose.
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
		return drain(tank.storage, tank.index, amount, simulate);
	}

	/**
	 * Fills the best tank of one storage; returns the accepted amount.
	 */
	public static int fillAny(BackpackStorage storage, FluidStack fluid, boolean simulate) {
		if (storage == null || fluid == null || fluid.isEmpty()) return 0;
		Tank target = forFill(tanks(storage), fluid);
		return target == null ? 0 : fill(target, fluid, simulate);
	}

	/**
	 * Drains a matching fluid from every tank holding it, stopping at the requested amount.
	 */
	public static FluidStack drainAny(BackpackStorage storage, FluidStack resource, boolean simulate) {
		if (storage == null || resource == null || resource.isEmpty()) return FluidStack.EMPTY;
		FluidStack result = FluidStack.EMPTY;
		int left = resource.getAmount();
		for (int i = 0; i < tankCount(storage) && left > 0; i++) {
			FluidStack cur = storage.rawTank(i);
			if (cur.isEmpty() || !FluidStack.isSameFluidSameComponents(cur, resource)) continue;
			FluidStack got = drain(storage, i, left, simulate);
			if (got.isEmpty()) continue;
			if (result.isEmpty()) result = got.copy();
			else result.grow(got.getAmount());
			left -= got.getAmount();
		}
		return result;
	}

	/**
	 * Drains from the first non-empty tank; later different fluids are never mixed in one result.
	 */
	public static FluidStack drainAny(BackpackStorage storage, int maxDrain, boolean simulate) {
		if (storage == null || maxDrain <= 0) return FluidStack.EMPTY;
		FluidStack result = FluidStack.EMPTY;
		int left = maxDrain;
		for (int i = 0; i < tankCount(storage) && left > 0; i++) {
			FluidStack cur = storage.rawTank(i);
			if (cur.isEmpty()) continue;
			if (!result.isEmpty() && !FluidStack.isSameFluidSameComponents(result, cur)) break;
			FluidStack got = drain(storage, i, left, simulate);
			if (got.isEmpty()) continue;
			if (result.isEmpty()) result = got.copy();
			else result.grow(got.getAmount());
			left -= got.getAmount();
		}
		return result;
	}

	/**
	 * Runs one container item through the tank rules; returns {@link FluidActionResult#FAILURE} on
	 * failure. A success may still carry an empty result if the container is consumed.
	 */
	public static FluidActionResult processContainer(BackpackStorage storage, int index, ItemStack single,
													 @Nullable Player player) {
		if (storage == null || single == null || single.isEmpty()) return FluidActionResult.FAILURE;
		if (capacity(storage, index) <= 0) return FluidActionResult.FAILURE;
		BackpackTankHandler handler = new BackpackTankHandler(storage, index);
		var contained = FluidUtil.getFluidContained(single);
		return contained.isPresent()
				? FluidUtil.tryEmptyContainer(single, handler, Integer.MAX_VALUE, player, true)
				: FluidUtil.tryFillContainer(single, handler, Integer.MAX_VALUE, player, true);
	}

	public static void clearTank(BackpackStorage storage, int index) {
		if (storage == null || index < 0 || index >= tankCount(storage)) return;
		storage.rawTankSet(index, FluidStack.EMPTY);
	}

	public static void toggleLock(BackpackStorage storage, int index) {
		if (storage == null || index < 0 || index >= tankCount(storage)) return;
		FluidStack lock = storage.rawTankLock(index);
		if (!lock.isEmpty()) {
			storage.rawTankLockSet(index, FluidStack.EMPTY);
			return;
		}
		FluidStack fluid = storage.rawTank(index);
		if (!fluid.isEmpty()) storage.rawTankLockSet(index, fluid.copyWithAmount(1));
	}

	public static void swapTanks(BackpackStorage storage, int a, int b) {
		if (storage == null) return;
		int count = tankCount(storage);
		if (a < 0 || b < 0 || a >= count || b >= count || a == b) return;
		FluidStack fa = storage.rawTank(a), fb = storage.rawTank(b);
		FluidStack la = storage.rawTankLock(a), lb = storage.rawTankLock(b);
		storage.rawTankSet(a, fb);
		storage.rawTankSet(b, fa);
		storage.rawTankLockSet(a, lb);
		storage.rawTankLockSet(b, la);
	}

	/**
	 * One millibucket of water puts out the wearer's fire, whichever tank this backpack holds it in.
	 * The first worn alias clears the fire ticks, so a second alias of the same UUID sees the wearer
	 * no longer on fire and spends nothing.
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
			FluidStack fluid = storage.rawTank(i);
			if (fluid.isEmpty() || !fluid.is(tag)) continue;
			storage.rawTankSet(i, fluid.getAmount() <= 1
					? FluidStack.EMPTY : fluid.copyWithAmount(fluid.getAmount() - 1));
			return true;
		}
		return false;
	}

}
