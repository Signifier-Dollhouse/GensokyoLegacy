package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackFluids;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackTankHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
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

	private BackpackTankHandler tank(BackpackStorage st, int index) {
		return new BackpackTankHandler(st, index, () -> BackpackFluids.capacity(st, index));
	}

	@Override
	public int getTanks() {
		return BackpackFluids.tankCount(storage());
	}

	@Override
	public @NotNull FluidStack getFluidInTank(int tank) {
		BackpackStorage st = storage();
		return tank >= 0 && tank < BackpackFluids.tankCount(st) ? st.getTank(tank) : FluidStack.EMPTY;
	}

	@Override
	public int getTankCapacity(int tank) {
		BackpackStorage st = storage();
		return tank >= 0 && tank < BackpackFluids.tankCount(st) ? BackpackFluids.capacity(st, tank) : 0;
	}

	@Override
	public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
		BackpackStorage st = storage();
		return tank >= 0 && tank < BackpackFluids.tankCount(st) && tank(st, tank).isFluidValid(0, stack);
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		if (resource.isEmpty()) return 0;
		BackpackStorage st = storage();
		List<BackpackFluids.Tank> tanks = new ArrayList<>();
		for (int i = 0; i < BackpackFluids.tankCount(st); i++) {
			tanks.add(new BackpackFluids.Tank(ItemStack.EMPTY, st, i));
		}
		BackpackFluids.Tank target = BackpackFluids.forFill(tanks, resource);
		return target == null ? 0 : BackpackFluids.fill(target, resource, action == FluidAction.SIMULATE);
	}

	@Override
	public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
		if (resource.isEmpty()) return FluidStack.EMPTY;
		BackpackStorage st = storage();
		for (int i = 0; i < BackpackFluids.tankCount(st); i++) {
			FluidStack got = tank(st, i).drain(resource, action);
			if (!got.isEmpty()) return got;
		}
		return FluidStack.EMPTY;
	}

	@Override
	public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
		if (maxDrain <= 0) return FluidStack.EMPTY;
		BackpackStorage st = storage();
		FluidStack result = FluidStack.EMPTY;
		int left = maxDrain;
		for (int i = 0; i < BackpackFluids.tankCount(st) && left > 0; i++) {
			FluidStack got = tank(st, i).drain(left, action);
			if (got.isEmpty()) continue;
			if (result.isEmpty()) result = got;
			else result.grow(got.getAmount());
			left -= got.getAmount();
		}
		return result;
	}

}
