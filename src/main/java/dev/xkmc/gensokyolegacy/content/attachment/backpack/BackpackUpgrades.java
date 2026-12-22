package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/**
 * Shared upgrade facade: validates an upgrade transition against tanks, stacking and doll limits,
 * applies it atomically, trims fluid and lock state of dropped rightmost tanks, and asks open
 * storage to relocate items when tank columns or doll slots cover more open slots.
 */
public class BackpackUpgrades {

	public static final int SIZE = BackpackSection.UPGRADE.size;
	public static final int MAX_TANKS = BackpackStorage.TANK_SLOTS;

	/**
	 * Read-only state needed to validate one upgrade slot transition on either side of the menu.
	 */
	public interface View {

		ItemStack get(int index);

		int tankAmount(int index);

		boolean dollOccupied();

		boolean oversized();

	}

	private final BackpackStorage storage;
	private final View view;

	public BackpackUpgrades(BackpackStorage storage) {
		this.storage = storage;
		this.view = new View() {
			@Override
			public ItemStack get(int index) {
				return BackpackUpgrades.this.get(index);
			}

			@Override
			public int tankAmount(int index) {
				if (index < 0 || index >= MAX_TANKS) return 0;
				FluidStack fluid = storage.rawTank(index);
				return fluid.isEmpty() ? 0 : fluid.getAmount();
			}

			@Override
			public boolean dollOccupied() {
				return BackpackUpgrades.dollOccupied(storage);
			}

			@Override
			public boolean oversized() {
				return BackpackUpgrades.oversized(storage);
			}
		};
	}

	public int size() {
		return SIZE;
	}

	public ItemStack get(int index) {
		if (index < 0 || index >= SIZE) return ItemStack.EMPTY;
		ItemStack stack = storage.rawUpgrade(index);
		return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
	}

	public static boolean dollOccupied(BackpackStorage storage) {
		if (storage == null) return false;
		for (int i = 0; i < BackpackSection.DOLL.size; i++) {
			if (!storage.rawGet(BackpackSection.DOLL, i).isEmpty()) return true;
		}
		return false;
	}

	public static boolean oversized(BackpackStorage storage) {
		if (storage == null) return false;
		return new BackpackOpenStorage(storage).hasOversizedWithoutStacking()
				|| new BackpackSecuredStorage(storage).hasOversizedWithoutStacking();
	}

	public static int count(BackpackStorage storage, Item item) {
		if (storage == null) return 0;
		int count = 0;
		for (int i = 0; i < SIZE; i++) {
			ItemStack stack = storage.rawUpgrade(i);
			if (stack.is(item)) count += stack.getCount();
		}
		return count;
	}

	/**
	 * Open slot designated by upgrade index {@code i}: the adjacent cell in row {@code i}, column 0.
	 */
	public static int reservedSlot(int upgradeIndex) {
		if (upgradeIndex < 0 || upgradeIndex >= SIZE) return -1;
		return upgradeIndex * BackpackOpenStorage.COLUMNS;
	}

	/**
	 * Open slot appointed by the upgrade in index {@code upgradeIndex}, or -1 if it appoints none.
	 */
	public static int appointedSlot(int upgradeIndex, @Nullable ItemStack upgrade) {
		if (upgrade == null || !upgrade.is(GLItems.IRON_DRAGONFLY.get())) return -1;
		return reservedSlot(upgradeIndex);
	}

	public static boolean hasStacking(BackpackStorage storage) {
		if (storage == null) return false;
		for (int i = 0; i < SIZE; i++) {
			if (storage.rawUpgrade(i).is(GLItems.STACKING_UPGRADE.get())) return true;
		}
		return false;
	}

	public static boolean hasTanks(BackpackStorage storage) {
		if (storage == null) return false;
		for (int i = 0; i < SIZE; i++) {
			if (storage.rawUpgrade(i).is(GLItems.FLUID_TANK.get())) return true;
		}
		return false;
	}

	public static boolean hasDollUpgrade(BackpackStorage storage) {
		if (storage == null) return false;
		for (int i = 0; i < SIZE; i++) {
			if (storage.rawUpgrade(i).is(GLItems.DOLL_UPGRADE.get())) return true;
		}
		return false;
	}

	/**
	 * One tank per fluid tank upgrade item, numbered left to right rather than by upgrade slot.
	 */
	public static int tankCount(BackpackStorage storage) {
		if (storage == null) return 0;
		int count = 0;
		for (int i = 0; i < SIZE; i++) {
			ItemStack stack = storage.rawUpgrade(i);
			if (stack.is(GLItems.FLUID_TANK.get())) count += stack.getCount();
		}
		return Math.min(count, MAX_TANKS);
	}

	public static int stackingCount(BackpackStorage storage) {
		if (storage == null) return 0;
		int count = 0;
		for (int i = 0; i < SIZE; i++) {
			ItemStack stack = storage.rawUpgrade(i);
			if (stack.is(GLItems.FLUID_STACKING_UPGRADE.get())) count += stack.getCount();
		}
		return count;
	}

	private static ItemStack normalize(@Nullable ItemStack stack) {
		if (stack == null || stack.isEmpty()) return ItemStack.EMPTY;
		return stack.copy();
	}

	/**
	 * Whether replacing the upgrade at {@code index} with {@code next} leaves the backpack valid:
	 * shared upgrade slots hold one upgrade item each; dropped rightmost tanks must be empty, no
	 * tank may exceed the new capacity, and removing the last stacking upgrade must not leave an
	 * oversized item stack.
	 */
	public static boolean canSet(View view, int index, @Nullable ItemStack next) {
		if (index < 0 || index >= SIZE) return false;
		ItemStack normalized = normalize(next);
		if (!normalized.isEmpty()) {
			if (normalized.getCount() != 1) return false;
			if (!normalized.is(GLTagGen.BACKPACK_UPGRADE)) return false;
		}
		int oldTanks = 0;
		int oldFluidStacking = 0;
		int oldItemStacking = 0;
		boolean oldDoll = false;
		for (int i = 0; i < SIZE; i++) {
			ItemStack stack = view.get(i);
			if (stack == null || stack.isEmpty()) continue;
			if (stack.is(GLItems.FLUID_TANK.get())) oldTanks += stack.getCount();
			if (stack.is(GLItems.FLUID_STACKING_UPGRADE.get())) oldFluidStacking += stack.getCount();
			if (stack.is(GLItems.STACKING_UPGRADE.get())) oldItemStacking += stack.getCount();
			if (stack.is(GLItems.DOLL_UPGRADE.get())) oldDoll = true;
		}
		int tanks = 0;
		int fluidStacking = 0;
		int itemStacking = 0;
		boolean newDoll = false;
		for (int i = 0; i < SIZE; i++) {
			ItemStack stack = i == index ? normalized : view.get(i);
			if (stack == null || stack.isEmpty()) continue;
			if (stack.is(GLItems.FLUID_TANK.get())) tanks += stack.getCount();
			if (stack.is(GLItems.FLUID_STACKING_UPGRADE.get())) fluidStacking += stack.getCount();
			if (stack.is(GLItems.STACKING_UPGRADE.get())) itemStacking += stack.getCount();
			if (stack.is(GLItems.DOLL_UPGRADE.get())) newDoll = true;
		}
		if (tanks > MAX_TANKS) return false;
		int newCount = Math.min(tanks, MAX_TANKS);
		int oldCount = Math.min(oldTanks, MAX_TANKS);
		for (int i = newCount; i < oldCount; i++) {
			if (view.tankAmount(i) > 0) return false;
		}
		int cap = BackpackFluids.capacityForCount(fluidStacking);
		for (int i = 0; i < newCount; i++) {
			if (view.tankAmount(i) > cap) return false;
		}
		if (oldDoll && !newDoll && view.dollOccupied()) return false;
		if (oldItemStacking > 0 && itemStacking <= 0 && view.oversized()) return false;
		return true;
	}

	public static boolean canPlace(View view, int index, @Nullable ItemStack incoming) {
		if (incoming == null || incoming.isEmpty() || index < 0 || index >= SIZE) return false;
		ItemStack cur = view.get(index);
		if (cur != null && !cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, incoming))
			return canSet(view, index, cur);
		return canSet(view, index, incoming.copyWithCount(1));
	}

	public static boolean canRemove(View view, int index, int count) {
		ItemStack stack = view.get(index);
		if (stack == null || stack.isEmpty() || count <= 0) return true;
		int take = Math.min(count, stack.getCount());
		ItemStack next = stack.copy();
		next.shrink(take);
		return canSet(view, index, next.isEmpty() ? ItemStack.EMPTY : next);
	}

	public static int maxRemovable(View view, int index) {
		ItemStack stack = view.get(index);
		if (stack == null || stack.isEmpty()) return 0;
		for (int i = stack.getCount(); i >= 1; i--) {
			if (canRemove(view, index, i)) return i;
		}
		return 0;
	}

	public boolean canSet(int index, @Nullable ItemStack next) {
		return canSet(view, index, next);
	}

	public boolean canPlace(int index, ItemStack incoming) {
		return canPlace(view, index, incoming);
	}

	public boolean canRemove(int index) {
		return canSet(view, index, ItemStack.EMPTY);
	}

	public boolean canRemove(int index, int count) {
		return canRemove(view, index, count);
	}

	/**
	 * How many items may be removed from this upgrade slot right now; partial stacks can still drop
	 * only the rightmost tanks they actually remove.
	 */
	public int maxRemovable(int index) {
		return maxRemovable(view, index);
	}

	public boolean set(int index, @Nullable ItemStack next, @Nullable Player actor) {
		if (!canSet(index, next)) return false;
		ItemStack normalized = normalize(next);
		int oldCount = tankCount(storage);
		boolean oldDoll = hasDollUpgrade(storage);
		storage.rawUpgradeSet(index, normalized);
		int newCount = tankCount(storage);
		boolean newDoll = hasDollUpgrade(storage);
		int start = Math.min(oldCount, newCount);
		for (int i = start; i < MAX_TANKS; i++) {
			if (!storage.rawTank(i).isEmpty()) storage.rawTankSet(i, FluidStack.EMPTY);
			if (!storage.rawTankLock(i).isEmpty()) storage.rawTankLockSet(i, FluidStack.EMPTY);
		}
		if (newCount > oldCount || newDoll && !oldDoll) {
			new BackpackOpenStorage(storage).relocateDisabledColumns(actor);
		}
		return true;
	}

	public ItemStack remove(int index, int count, @Nullable Player actor) {
		if (index < 0 || index >= SIZE || count <= 0) return ItemStack.EMPTY;
		ItemStack cur = get(index);
		if (cur.isEmpty()) return ItemStack.EMPTY;
		int take = Math.min(count, maxRemovable(index));
		if (take <= 0) return ItemStack.EMPTY;
		ItemStack remain = cur.copy();
		ItemStack ans = remain.split(take);
		if (!set(index, remain.isEmpty() ? ItemStack.EMPTY : remain, actor)) return ItemStack.EMPTY;
		return ans;
	}

	public void clear(@Nullable Player actor) {
		for (int i = 0; i < SIZE; i++) {
			ItemStack cur = get(i);
			if (!cur.isEmpty()) remove(i, cur.getCount(), actor);
		}
	}

	public void markDirty() {
		storage.setDirty();
	}

}
