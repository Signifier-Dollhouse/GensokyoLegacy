package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackFluids;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStacking;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackTankHandler;
import dev.xkmc.gensokyolegacy.content.block.functional.backpack.BackpackBlockEntity;
import dev.xkmc.gensokyolegacy.content.item.doll.DollItem;
import dev.xkmc.gensokyolegacy.init.data.GLTagGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.l2core.base.menu.base.BaseContainerMenu;
import dev.xkmc.l2core.base.menu.base.MenuLayoutConfig;
import dev.xkmc.l2menustacker.init.L2MenuStacker;
import dev.xkmc.l2menustacker.screen.packets.CacheMouseToClient;
import dev.xkmc.l2menustacker.screen.source.PlayerSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;
import java.util.function.Predicate;

/**
 * One menu per page. The rightmost columns of the open page are fluid tanks; item slots there are
 * inactive and their contents are pushed left or returned when a tank is installed. Gadgets stay on
 * the handle, shared upgrades and tanks live in saved data.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class BackpackMenu extends BaseContainerMenu<BackpackMenu> {

	public static final int PLAYER_SIZE = 36;
	public static final int CONTENT_START = 36;
	public static final int UPGRADE_SIZE = BackpackUpgradeData.SIZE;
	public static final int RESERVED_START = CONTENT_START + UPGRADE_SIZE;
	public static final int INPUT_START = CONTENT_START + BackpackSection.OPEN.size;
	public static final int OUTPUT_START = INPUT_START + UPGRADE_SIZE;
	public static final int DOLL_SIZE = BackpackSection.DOLL.size;
	public static final int CONSUMABLE_START = CONTENT_START + DOLL_SIZE;
	public static final int CONSUMABLE_SIZE = BackpackSection.CONSUMABLE.size;
	public static final int MIRROR_START = CONSUMABLE_START + CONSUMABLE_SIZE;

	public static final int PAGE_BUTTON = 100;
	public static final int TANK_CONFIG = 300;
	public static final int TANK_ACTIONS = 4;
	private static final int MIRROR_X = -1000;
	private static final int GRID_COLS = 9;
	private static final int GRID_ROWS = 6;

	private final BackpackKind kind;
	private final BackpackPage page;
	private final @Nullable PlayerSlot<?> slot;
	private final @Nullable BlockPos pos;
	private final @Nullable UUID id;
	private final @Nullable BackpackStorage storage;
	private final Player player;

	private final SimpleContainer fluidInput = new SimpleContainer(UPGRADE_SIZE);
	private final SimpleContainer fluidOutput = new SimpleContainer(UPGRADE_SIZE);
	private final int[] tankId = new int[UPGRADE_SIZE];
	private final int[] tankAmount = new int[UPGRADE_SIZE];
	private final int[] tankLock = new int[UPGRADE_SIZE];
	private int clientTankCount;
	private int clientTankCapacity;
	private int lastTankCount;

	private @Nullable SimpleContainer lockMirror;

	public static BackpackMenu fromNetwork(MenuType<?> type, int wid, Inventory inv,
										   @Nullable RegistryFriendlyByteBuf buf) {
		BackpackKind kind = buf == null ? BackpackKind.NITORI : BackpackKind.byNetwork(buf.readByte());
		BackpackPage page = buf == null ? BackpackPage.OPEN : BackpackPage.byNetwork(buf.readByte());
		return new BackpackMenu(type, wid, inv, null, null, null, kind, page);
	}

	public BackpackMenu(@Nullable MenuType<?> type, int wid, Inventory plInv,
						@Nullable PlayerSlot<?> slot, @Nullable BlockPos pos,
						@Nullable UUID id, BackpackKind kind, BackpackPage page) {
		super(type, wid, plInv, page.sprite(), menu -> new SimpleContainer(0), false);
		this.kind = kind;
		this.page = page;
		this.slot = slot;
		this.pos = pos;
		this.id = id;
		this.player = plInv.player;
		MinecraftServer server = plInv.player.getServer();
		this.storage = id != null && server != null && !plInv.player.level().isClientSide()
				? BackpackStorage.resolve(server, id) : null;
		this.lastTankCount = BackpackFluids.tankCount(storage);
		if (storage != null) storage.onOpen(plInv.player);
		for (int i = 0; i < UPGRADE_SIZE * 3 + 2; i++) {
			addDataSlot(DataSlot.forContainer(tankData(), i));
		}
		switch (page) {
			case OPEN -> {
				addSection(BackpackSection.OPEN, page.comp(BackpackSection.OPEN),
						stack -> GLBackpacks.isValidContent(stack));
				addGrid(fluidInput, "fluid_input", i -> this::canPlaceContainer);
				addGrid(fluidOutput, "fluid_output", i -> stack -> false);
			}
			case SECURED -> addSection(BackpackSection.SECURED, page.comp(BackpackSection.SECURED),
					stack -> GLBackpacks.isValidContent(stack));
			case GADGET -> addGadget(plInv.player);
			case CONSUMABLE -> addConsumable();
			case UPGRADE -> addUpgradePage();
		}
	}

	/**
	 * Two synced ints per tank (fluid id and amount), plus the tank count and shared capacity.
	 * On the server the getters read saved data; on the client the setters fill these arrays.
	 */
	private ContainerData tankData() {
		return new ContainerData() {
			@Override
			public int get(int index) {
				if (index < UPGRADE_SIZE * 2) {
					int tank = index / 2;
					return index % 2 == 0 ? readTankId(tank) : readTankAmount(tank);
				}
				if (index < UPGRADE_SIZE * 3) return readTankLock(index - UPGRADE_SIZE * 2);
				return index == UPGRADE_SIZE * 3 ? tankCount() : tankCapacity();
			}

			@Override
			public void set(int index, int value) {
				if (index < UPGRADE_SIZE * 2) {
					int tank = index / 2;
					if (index % 2 == 0) tankId[tank] = value;
					else tankAmount[tank] = value;
				} else if (index < UPGRADE_SIZE * 3) {
					tankLock[index - UPGRADE_SIZE * 2] = value;
				} else if (index == UPGRADE_SIZE * 3) {
					clientTankCount = value;
				} else {
					clientTankCapacity = value;
				}
			}

			@Override
			public int getCount() {
				return UPGRADE_SIZE * 3 + 2;
			}
		};
	}

	private int readTankId(int index) {
		FluidStack fluid = storage == null ? FluidStack.EMPTY : storage.getTank(index);
		return fluid.isEmpty() ? -1 : BuiltInRegistries.FLUID.getId(fluid.getFluid());
	}

	private int readTankAmount(int index) {
		return storage == null ? 0 : storage.getTank(index).getAmount();
	}

	private int readTankLock(int index) {
		FluidStack fluid = storage == null ? FluidStack.EMPTY : storage.getTankLock(index);
		return fluid.isEmpty() ? -1 : BuiltInRegistries.FLUID.getId(fluid.getFluid());
	}

	/**
	 * Tanks occupy the rightmost columns; the client reads the count from the synced data slot.
	 */
	public int tankCount() {
		return player.level().isClientSide() ? clientTankCount : BackpackFluids.tankCount(storage);
	}

	public int tankCapacity() {
		return player.level().isClientSide() ? clientTankCapacity : BackpackFluids.maxCapacity(storage);
	}

	private int itemColumns() {
		return Math.max(0, GRID_COLS - tankCount());
	}

	private BooleanSupplier stacking() {
		return () -> BackpackStacking.hasUpgrade(storage);
	}

	private SimpleContainer container(BackpackSection section) {
		return storage != null ? new BackpackContainer(storage, section) : new SimpleContainer(section.size);
	}

	private void addSection(BackpackSection section, String comp, Predicate<ItemStack> pred) {
		SimpleContainer cont = container(section);
		MenuLayoutConfig.Rect r = getLayout().getComp(comp);
		boolean open = section == BackpackSection.OPEN;
		for (int row = 0; row < r.ry; row++) {
			for (int col = 0; col < r.rx; col++) {
				int i = col + row * r.rx;
				int x = r.x + col * r.w;
				int y = r.y + row * r.h;
				int colIdx = col;
				BackpackSlot slot = new BackpackSlot(cont, i, x, y, pred, stacking()) {
					private boolean usable() {
						return !open || colIdx < itemColumns();
					}

					@Override
					public boolean mayPlace(ItemStack stack) {
						return usable() && super.mayPlace(stack);
					}

					@Override
					public boolean mayPickup(Player p) {
						return usable() && super.mayPickup(p);
					}

					@Override
					public boolean isActive() {
						return usable();
					}
				};
				addSlot(slot);
			}
		}
	}

	private void addUpgradePage() {
		SimpleContainer upgrades = storage != null ? new BackpackSharedUpgradeContainer(storage)
				: new SimpleContainer(UPGRADE_SIZE);
		addGrid(upgrades, "upgrade", i -> stack -> stack.is(GLTagGen.BACKPACK_UPGRADE));
	}

	private void addGrid(SimpleContainer cont, String comp, IntFunction<Predicate<ItemStack>> pred) {
		boolean fluid = comp.startsWith("fluid_");
		boolean upgrade = comp.equals("upgrade");
		MenuLayoutConfig.Rect r = getLayout().getComp(comp);
		for (int row = 0; row < r.ry; row++) {
			for (int col = 0; col < r.rx; col++) {
				int i = col + row * r.rx;
				int x = r.x + col * r.w;
				int y = r.y + row * r.h;
				int colIdx = col;
				BackpackSlot slot = new BackpackSlot(cont, i, x, y, pred.apply(i)) {
					private boolean usable() {
						return !fluid || colIdx >= itemColumns();
					}

					private boolean removable() {
						return !upgrade || storage == null || BackpackFluids.canRemoveUpgrade(storage, i);
					}

					@Override
					public boolean mayPlace(ItemStack stack) {
						if (!usable() || !super.mayPlace(stack)) return false;
						if (!removable()) {
							ItemStack cur = cont.getItem(i);
							return cur.isEmpty() || ItemStack.isSameItemSameComponents(cur, stack);
						}
						return true;
					}

					@Override
					public boolean mayPickup(Player p) {
						return usable() && removable() && super.mayPickup(p);
					}

					@Override
					public boolean isActive() {
						return usable();
					}
				};
				addSlot(slot);
			}
		}
	}

	private boolean canPlaceContainer(ItemStack stack) {
		return FluidUtil.getFluidHandler(stack).isPresent() || FluidUtil.getFluidContained(stack).isPresent();
	}

	private void addGadget(Player player) {
		SimpleContainer cont = gadgetContainer(player);
		MenuLayoutConfig.Rect r = getLayout().getComp(page.comp(BackpackSection.UPGRADE));
		for (int row = 0; row < r.ry; row++) {
			for (int col = 0; col < r.rx; col++) {
				int i = col + row * r.rx;
				int x = r.x + col * r.w;
				int y = r.y + row * r.h;
				addSlot(new BackpackSlot(cont, i, x, y, stack -> stack.is(GLTagGen.BACKPACK_GADGET)));
			}
		}
		SimpleContainer fuel = reservedContainer(player);
		MenuLayoutConfig.Rect rr = getLayout().getComp("reserved");
		for (int row = 0; row < rr.ry; row++) {
			for (int col = 0; col < rr.rx; col++) {
				int i = col + row * rr.rx;
				int x = rr.x + col * rr.w;
				int y = rr.y + row * rr.h;
				BackpackSlot slot = new BackpackSlot(fuel, i, x, y, stack -> mayPlaceReserved(i, stack)) {
					@Override
					public boolean isActive() {
						return isSlotUnlocked(i);
					}
				};
				slot.setPickup(() -> isSlotUnlocked(i));
				addSlot(slot);
			}
		}
	}

	private boolean mayPlaceReserved(int index, ItemStack stack) {
		return isSlotUnlocked(index) && stack.getBurnTime(null) > 0;
	}

	public boolean isSlotUnlocked(int index) {
		if (page != BackpackPage.GADGET || index < 0 || index >= UPGRADE_SIZE) return false;
		return getSlot(CONTENT_START + index).getItem().is(GLItems.IRON_DRAGONFLY.get());
	}

	private SimpleContainer gadgetContainer(Player player) {
		if (player.level().isClientSide()) return new SimpleContainer(BackpackSection.UPGRADE.size);
		if (slot != null) {
			ItemStack stack = slot.getItem(player);
			if (!(stack.getItem() instanceof AbstractBackpackItem)) {
				return new SimpleContainer(BackpackSection.UPGRADE.size);
			}
			return new BackpackUpgradeContainer(GLBackpacks.getUpgrades(stack).active(), active -> {
				ItemStack cur = slot.getItem(player);
				if (cur.getItem() instanceof AbstractBackpackItem && id != null
						&& id.equals(GLBackpacks.getUuid(cur))) {
					GLBackpacks.setUpgrades(cur, new BackpackUpgradeData(active,
							GLBackpacks.getUpgrades(cur).reserved()));
				}
			}, false);
		}
		if (pos != null && player.level().getBlockEntity(pos) instanceof BackpackBlockEntity be) {
			return new BackpackUpgradeContainer(be);
		}
		return new SimpleContainer(BackpackSection.UPGRADE.size);
	}

	private SimpleContainer reservedContainer(Player player) {
		if (player.level().isClientSide()) return new SimpleContainer(UPGRADE_SIZE);
		if (slot != null) {
			ItemStack stack = slot.getItem(player);
			if (!(stack.getItem() instanceof AbstractBackpackItem)) return new SimpleContainer(UPGRADE_SIZE);
			return new BackpackUpgradeContainer(GLBackpacks.getUpgrades(stack).reserved(), reserved -> {
				ItemStack cur = slot.getItem(player);
				if (cur.getItem() instanceof AbstractBackpackItem && id != null
						&& id.equals(GLBackpacks.getUuid(cur))) {
					GLBackpacks.setUpgrades(cur, new BackpackUpgradeData(
							GLBackpacks.getUpgrades(cur).active(), reserved));
				}
			}, true);
		}
		if (pos != null && player.level().getBlockEntity(pos) instanceof BackpackBlockEntity be) {
			return new BackpackUpgradeContainer(be, true);
		}
		return new SimpleContainer(UPGRADE_SIZE);
	}

	private void addConsumable() {
		SimpleContainer doll = container(BackpackSection.DOLL);
		MenuLayoutConfig.Rect dollRect = getLayout().getComp(page.comp(BackpackSection.DOLL));
		for (int col = 0; col < dollRect.rx; col++) {
			int x = dollRect.x + col * dollRect.w;
			addSlot(new BackpackSlot(doll, col, x, dollRect.y, stack -> stack.getItem() instanceof DollItem));
		}

		SimpleContainer consumable = container(BackpackSection.CONSUMABLE);
		lockMirror = storage != null ? new BackpackContainer(storage, null) : new SimpleContainer(CONSUMABLE_SIZE);
		MenuLayoutConfig.Rect rect = getLayout().getComp(page.comp(BackpackSection.CONSUMABLE));
		for (int row = 0; row < rect.ry; row++) {
			for (int col = 0; col < rect.rx; col++) {
				int i = col + row * rect.rx;
				int x = rect.x + col * rect.w;
				int y = rect.y + row * rect.h;
				addSlot(new BackpackSlot(consumable, i, x, y, stack -> mayPlaceConsumable(i, stack), stacking()));
			}
		}

		for (int i = 0; i < CONSUMABLE_SIZE; i++) {
			addSlot(new LockSlot(lockMirror, i, MIRROR_X, MIRROR_X));
		}
	}

	private boolean mayPlaceConsumable(int index, ItemStack stack) {
		if (!GLBackpacks.isConsumable(stack)) return false;
		ItemStack lock = lockMirror == null ? ItemStack.EMPTY : lockMirror.getItem(index);
		return lock.isEmpty() || ItemStack.isSameItemSameComponents(lock, stack);
	}

	@Override
	public void broadcastChanges() {
		if (!player.level().isClientSide()) {
			int count = BackpackFluids.tankCount(storage);
			if (count != lastTankCount) {
				lastTankCount = count;
				relocateOpenItems(count);
			}
			if (page == BackpackPage.OPEN) processContainers();
		}
		super.broadcastChanges();
	}

	/**
	 * Items in columns taken by new tanks merge into the remaining open slots; anything that does not
	 * fit goes back to the player or onto the ground.
	 */
	private void relocateOpenItems(int count) {
		if (storage == null) return;
		int keep = Math.max(0, GRID_COLS - count) * GRID_ROWS;
		boolean stackAll = BackpackStacking.hasUpgrade(storage);
		for (int i = keep; i < BackpackSection.OPEN.size; i++) {
			ItemStack stack = storage.get(BackpackSection.OPEN, i);
			if (stack.isEmpty()) continue;
			int limit = stackAll ? 64 : Math.min(64, stack.getMaxStackSize());
			for (int j = 0; j < keep && !stack.isEmpty(); j++) {
				ItemStack cur = storage.get(BackpackSection.OPEN, j);
				if (cur.isEmpty()) {
					int n = Math.min(limit, stack.getCount());
					storage.set(BackpackSection.OPEN, j, stack.copyWithCount(n));
					stack.shrink(n);
				} else if (ItemStack.isSameItemSameComponents(cur, stack)) {
					int n = Math.min(limit - cur.getCount(), stack.getCount());
					if (n > 0) {
						storage.set(BackpackSection.OPEN, j, cur.copyWithCount(cur.getCount() + n));
						stack.shrink(n);
					}
				}
			}
			if (!stack.isEmpty() && !player.getInventory().add(stack.copy())) player.drop(stack.copy(), false);
			storage.set(BackpackSection.OPEN, i, ItemStack.EMPTY);
		}
	}

	/**
	 * An empty container is filled from its tank, a filled one is emptied into it; either way the
	 * resulting container moves to the output slot of that column.
	 */
	private void processContainers() {
		if (storage == null) return;
		for (int i = 0; i < BackpackFluids.tankCount(storage); i++) {
			int cap = BackpackFluids.capacity(storage, i);
			if (cap <= 0 || !fluidOutput.getItem(i).isEmpty()) continue;
			ItemStack held = fluidInput.getItem(i);
			if (held.isEmpty()) continue;
			IFluidHandler handler = new BackpackTankHandler(storage, i, () -> cap);
			var contained = FluidUtil.getFluidContained(held);
			var result = contained.isPresent()
					? FluidUtil.tryEmptyContainer(held, handler, Integer.MAX_VALUE, null, true)
					: FluidUtil.tryFillContainer(held, handler, Integer.MAX_VALUE, null, true);
			if (result.isSuccess()) {
				fluidInput.setItem(i, ItemStack.EMPTY);
				fluidOutput.setItem(i, result.getResult());
			}
		}
	}

	public BackpackKind getKind() {
		return kind;
	}

	public BackpackPage getPage() {
		return page;
	}

	public FluidStack getClientTank(int index) {
		int id = tankId[index];
		if (id < 0) return FluidStack.EMPTY;
		Fluid fluid = BuiltInRegistries.FLUID.byId(id);
		return fluid == null ? FluidStack.EMPTY : new FluidStack(fluid, Math.max(0, tankAmount[index]));
	}

	public int getTankCapacity(int index) {
		return tankCapacity();
	}

	public boolean isTankLocked(int index) {
		return tankLock[index] >= 0;
	}

	public static int inputSlot(int index) {
		return INPUT_START + index;
	}

	public static int outputSlot(int index) {
		return OUTPUT_START + index;
	}

	private int contentEnd() {
		return switch (page) {
			case OPEN -> OUTPUT_START + UPGRADE_SIZE;
			case SECURED -> CONTENT_START + BackpackSection.OPEN.size;
			case GADGET -> RESERVED_START + UPGRADE_SIZE;
			case UPGRADE -> CONTENT_START + UPGRADE_SIZE;
			case CONSUMABLE -> MIRROR_START;
		};
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		boolean moved;
		if (index < PLAYER_SIZE) {
			if (page == BackpackPage.CONSUMABLE) {
				if (stack.getItem() instanceof DollItem) {
					moved = moveItemStackTo(stack, CONTENT_START, CONSUMABLE_START, false);
				} else if (GLBackpacks.isConsumable(stack)) {
					moved = moveItemStackTo(stack, CONSUMABLE_START, MIRROR_START, false);
				} else {
					moved = false;
				}
			} else {
				moved = moveItemStackTo(stack, CONTENT_START, contentEnd(), false);
			}
		} else if (index < contentEnd()) {
			moved = moveItemStackTo(stack, 0, PLAYER_SIZE, true);
		} else {
			return ItemStack.EMPTY;
		}
		if (moved) slot.setChanged();
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		if (player.level().isClientSide() || id == null) return true;
		if (slot != null) {
			ItemStack stack = slot.getItem(player);
			return !stack.isEmpty() && id.equals(GLBackpacks.getUuid(stack));
		}
		if (pos != null) {
			return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64
					&& player.level().getBlockEntity(pos) instanceof BackpackBlockEntity be
					&& id.equals(be.getId());
		}
		return true;
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button >= PAGE_BUTTON && button < PAGE_BUTTON + BackpackPage.values().length) {
			BackpackPage target = BackpackPage.byNetwork(button - PAGE_BUTTON);
			if (!target.allowed(kind) || player.level().isClientSide()) return true;
			if (target == page || id == null || !(player instanceof ServerPlayer sp)) return false;
			BackpackMenuProvider provider = slot != null
					? BackpackMenuProvider.item(slot, id, kind)
					: pos != null ? BackpackMenuProvider.block(pos, id, kind) : null;
			if (provider == null) return false;
			ItemStack carried = getCarried();
			setCarried(ItemStack.EMPTY);
			L2MenuStacker.PACKET_HANDLER.toClientPlayer(new CacheMouseToClient(), sp);
			BackpackMenuProvider.open(sp, provider.withPage(target));
			sp.containerMenu.setCarried(carried);
			return true;
		}
		if (button >= TANK_CONFIG && button < TANK_CONFIG + UPGRADE_SIZE * TANK_ACTIONS) {
			if (page != BackpackPage.OPEN) return false;
			if (player.level().isClientSide()) return true;
			if (storage == null) return false;
			int index = (button - TANK_CONFIG) / TANK_ACTIONS;
			int action = (button - TANK_CONFIG) % TANK_ACTIONS;
			if (index >= BackpackFluids.tankCount(storage)) return false;
			tankAction(index, action);
			broadcastChanges();
			return true;
		}
		if (button >= 0 && button < CONSUMABLE_SIZE) {
			if (player.level().isClientSide()) return true;
			if (page != BackpackPage.CONSUMABLE || storage == null) return false;
			if (storage.isLocked(button)) storage.unlock(button);
			else storage.lock(button);
			broadcastChanges();
			return true;
		}
		return false;
	}

	private void tankAction(int index, int action) {
		switch (action) {
			case 0 -> storage.setTank(index, FluidStack.EMPTY);
			case 1 -> {
				FluidStack lock = storage.getTankLock(index);
				FluidStack fluid = storage.getTank(index);
				storage.setTankLock(index, lock.isEmpty() && !fluid.isEmpty() ? fluid : FluidStack.EMPTY);
			}
			case 2 -> swapTanks(index, index - 1);
			case 3 -> swapTanks(index, index + 1);
		}
	}

	private void swapTanks(int a, int b) {
		if (a < 0 || b < 0 || a >= BackpackFluids.tankCount(storage) || b >= BackpackFluids.tankCount(storage)) return;
		FluidStack fa = storage.getTank(a), fb = storage.getTank(b);
		FluidStack la = storage.getTankLock(a), lb = storage.getTankLock(b);
		storage.setTank(a, fb);
		storage.setTank(b, fa);
		storage.setTankLock(a, lb);
		storage.setTankLock(b, la);
	}

	/**
	 * Inactive lock mirror: never drawn, never hit-tested, and a max size of zero keeps
	 * {@code moveItemStackTo}'s merge branch from writing into it.
	 */
	private static class LockSlot extends Slot {

		private LockSlot(SimpleContainer cont, int index, int x, int y) {
			super(cont, index, x, y);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			return false;
		}

		@Override
		public boolean isActive() {
			return false;
		}

		@Override
		public int getMaxStackSize() {
			return 0;
		}

	}

}
