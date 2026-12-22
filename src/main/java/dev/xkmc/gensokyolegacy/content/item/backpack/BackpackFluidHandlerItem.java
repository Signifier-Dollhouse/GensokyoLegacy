package dev.xkmc.gensokyolegacy.content.item.backpack;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Item capability wrapper: the backpack stack is never consumed by fluid transfer, so
 * {@link #getContainer()} always returns it unchanged.
 */
public class BackpackFluidHandlerItem implements IFluidHandlerItem {

	private final ItemStack container;
	private final BackpackFluidHandler handler;

	public BackpackFluidHandlerItem(ItemStack container, MinecraftServer server, UUID id) {
		this.container = container;
		this.handler = new BackpackFluidHandler(server, id);
	}

	@Override
	public ItemStack getContainer() {
		return container;
	}

	@Override
	public int getTanks() {
		return handler.getTanks();
	}

	@Override
	public @NotNull FluidStack getFluidInTank(int tank) {
		return handler.getFluidInTank(tank);
	}

	@Override
	public int getTankCapacity(int tank) {
		return handler.getTankCapacity(tank);
	}

	@Override
	public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
		return handler.isFluidValid(tank, stack);
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		return handler.fill(resource, action);
	}

	@Override
	public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
		return handler.drain(resource, action);
	}

	@Override
	public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
		return handler.drain(maxDrain, action);
	}

}
