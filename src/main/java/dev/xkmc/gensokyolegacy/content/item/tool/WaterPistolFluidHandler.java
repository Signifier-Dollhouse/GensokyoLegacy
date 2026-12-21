package dev.xkmc.gensokyolegacy.content.item.tool;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

public class WaterPistolFluidHandler implements IFluidHandlerItem {

	private final ItemStack container;

	public WaterPistolFluidHandler(ItemStack container) {
		this.container = container;
	}

	@Override
	public ItemStack getContainer() {
		return container;
	}

	@Override
	public int getTanks() {
		return 1;
	}

	@Override
	public FluidStack getFluidInTank(int tank) {
		return NitoriWaterPistolItem.getFluid(container);
	}

	@Override
	public int getTankCapacity(int tank) {
		return NitoriWaterPistolItem.CAPACITY;
	}

	@Override
	public boolean isFluidValid(int tank, FluidStack stack) {
		return stack.is(FluidTags.WATER);
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		if (resource.isEmpty() || !isFluidValid(0, resource)) return 0;
		FluidStack current = getFluidInTank(0);
		if (!current.isEmpty() && !FluidStack.isSameFluidSameComponents(current, resource)) return 0;
		int amount = Math.min(resource.getAmount(), NitoriWaterPistolItem.CAPACITY - current.getAmount());
		if (amount <= 0) return 0;
		if (action.execute()) {
			FluidStack next = current.isEmpty()
					? resource.copyWithAmount(amount)
					: current.copyWithAmount(current.getAmount() + amount);
			NitoriWaterPistolItem.setFluid(container, next);
		}
		return amount;
	}

	@Override
	public FluidStack drain(FluidStack resource, FluidAction action) {
		FluidStack current = getFluidInTank(0);
		if (resource.isEmpty() || !FluidStack.isSameFluidSameComponents(current, resource)) {
			return FluidStack.EMPTY;
		}
		return drain(Math.min(resource.getAmount(), current.getAmount()), action);
	}

	@Override
	public FluidStack drain(int maxDrain, FluidAction action) {
		FluidStack current = getFluidInTank(0);
		int amount = Math.min(maxDrain, current.getAmount());
		if (amount <= 0) return FluidStack.EMPTY;
		if (action.execute()) {
			int left = current.getAmount() - amount;
			NitoriWaterPistolItem.setFluid(container, left <= 0 ? FluidStack.EMPTY : current.copyWithAmount(left));
		}
		return current.copyWithAmount(amount);
	}

}
