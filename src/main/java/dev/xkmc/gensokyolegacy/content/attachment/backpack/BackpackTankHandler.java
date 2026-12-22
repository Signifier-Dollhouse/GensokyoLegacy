package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;

/**
 * One shared-storage tank exposed as an {@link IFluidHandler}. Rules and capacity are read from
 * {@link BackpackFluids} on each call, so removing a fluid stacking upgrade takes effect at once.
 */
public class BackpackTankHandler implements IFluidHandler {

	private final BackpackStorage storage;
	private final int index;

	public BackpackTankHandler(BackpackStorage storage, int index) {
		this.storage = storage;
		this.index = index;
	}

	@Override
	public int getTanks() {
		return 1;
	}

	@Override
	public @NotNull FluidStack getFluidInTank(int tank) {
		return tank == 0 ? BackpackFluids.fluid(storage, index) : FluidStack.EMPTY;
	}

	@Override
	public int getTankCapacity(int tank) {
		return tank == 0 ? BackpackFluids.capacity(storage, index) : 0;
	}

	@Override
	public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
		return tank == 0 && BackpackFluids.canFill(storage, index, stack);
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		return BackpackFluids.fill(storage, index, resource, action == FluidAction.SIMULATE);
	}

	@Override
	public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
		return BackpackFluids.drain(storage, index, resource, action == FluidAction.SIMULATE);
	}

	@Override
	public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
		return BackpackFluids.drain(storage, index, maxDrain, action == FluidAction.SIMULATE);
	}

}
