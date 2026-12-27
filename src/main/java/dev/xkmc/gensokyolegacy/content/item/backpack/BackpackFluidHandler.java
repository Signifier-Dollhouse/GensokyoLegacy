package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackFluids;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Exposes the active tanks of one backpack to pipes and other fluid consumers. Only the numbered
 * tanks backed by fluid tank upgrades exist; both handles resolve the same shared storage.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class BackpackFluidHandler implements IFluidHandler {

	private final MinecraftServer server;
	private final UUID id;

	public BackpackFluidHandler(MinecraftServer server, UUID id) {
		this.server = server;
		this.id = id;
	}

	private BackpackStorage storage() {
		return BackpackStorage.resolve(server, id);
	}

	@Override
	public int getTanks() {
		return BackpackFluids.tankCount(storage());
	}

	@Override
	public @NotNull FluidStack getFluidInTank(int tank) {
		BackpackStorage st = storage();
		return tank >= 0 && tank < BackpackFluids.tankCount(st) ? BackpackFluids.fluid(st, tank) : FluidStack.EMPTY;
	}

	@Override
	public int getTankCapacity(int tank) {
		BackpackStorage st = storage();
		return tank >= 0 && tank < BackpackFluids.tankCount(st) ? BackpackFluids.capacity(st, tank) : 0;
	}

	@Override
	public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
		return BackpackFluids.canFill(storage(), tank, stack);
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		return BackpackFluids.fillAny(storage(), resource, action == FluidAction.SIMULATE);
	}

	@Override
	public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
		return BackpackFluids.drainAny(storage(), resource, action == FluidAction.SIMULATE);
	}

	@Override
	public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
		return BackpackFluids.drainAny(storage(), maxDrain, action == FluidAction.SIMULATE);
	}

}
