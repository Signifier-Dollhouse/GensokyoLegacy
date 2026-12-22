package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;

import java.util.function.IntSupplier;

/**
 * One shared-storage tank exposed as an {@link IFluidHandler}, so a container in the upgrade page can
 * be filled or emptied with the ordinary fluid utilities. The capacity supplier is read on each call
 * because removing a fluid stacking upgrade changes it.
 */
public class BackpackTankHandler implements IFluidHandler {

	private final BackpackStorage storage;
	private final int index;
	private final IntSupplier capacity;

	public BackpackTankHandler(BackpackStorage storage, int index, IntSupplier capacity) {
		this.storage = storage;
		this.index = index;
		this.capacity = capacity;
	}

	@Override
	public int getTanks() {
		return 1;
	}

	@Override
	public @NotNull FluidStack getFluidInTank(int tank) {
		return tank == 0 ? storage.getTank(index) : FluidStack.EMPTY;
	}

	@Override
	public int getTankCapacity(int tank) {
		return tank == 0 ? capacity.getAsInt() : 0;
	}

	@Override
	public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
		if (tank != 0 || stack.isEmpty()) return false;
		FluidStack lock = storage.getTankLock(index);
		return lock.isEmpty() || FluidStack.isSameFluidSameComponents(lock, stack);
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		if (resource.isEmpty() || !isFluidValid(0, resource)) return 0;
		FluidStack cur = storage.getTank(index);
		if (!cur.isEmpty() && !FluidStack.isSameFluidSameComponents(cur, resource)) return 0;
		int cap = capacity.getAsInt();
		int amount = Math.min(resource.getAmount(), cap - cur.getAmount());
		if (amount <= 0) return 0;
		if (action.execute()) {
			FluidStack next = cur.isEmpty() ? resource.copyWithAmount(amount)
					: cur.copyWithAmount(cur.getAmount() + amount);
			storage.setTank(index, next);
		}
		return amount;
	}

	@Override
	public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
		if (resource.isEmpty()) return FluidStack.EMPTY;
		FluidStack cur = storage.getTank(index);
		if (!FluidStack.isSameFluidSameComponents(cur, resource)) return FluidStack.EMPTY;
		return drain(Math.min(resource.getAmount(), cur.getAmount()), action);
	}

	@Override
	public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
		FluidStack cur = storage.getTank(index);
		int amount = Math.min(maxDrain, cur.getAmount());
		if (amount <= 0) return FluidStack.EMPTY;
		if (action.execute()) {
			storage.setTank(index, cur.getAmount() <= amount ? FluidStack.EMPTY
					: cur.copyWithAmount(cur.getAmount() - amount));
		}
		return cur.copyWithAmount(amount);
	}

}
