package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackConsumableStorage;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackFluids;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackOpenStorage;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSectionStorage;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStacking;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackUpgrades;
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
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerCopySlot;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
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
	public static final int GADGET_SIZE = BackpackUpgradeData.SIZE;
	public static final int UPGRADE_SIZE = BackpackUpgrades.SIZE;
	public static final int RESERVED_START = CONTENT_START + GADGET_SIZE;
	public static final int DOLL_SIZE = BackpackSection.DOLL.size;
	public static final int OPEN_SIZE = BackpackSection.OPEN.size;
	public static final int CONSUMABLE_START = CONTENT_START;
	public static final int CONSUMABLE_SIZE = BackpackSection.CONSUMABLE.size;
	public static final int MIRROR_START = CONSUMABLE_START + CONSUMABLE_SIZE;
	public static final int OPEN_STORAGE_START = CONTENT_START + UPGRADE_SIZE;
	public static final int OPEN_DOLL_START = OPEN_STORAGE_START + OPEN_SIZE;
	public static final int OPEN_END = OPEN_DOLL_START + DOLL_SIZE;
	public static final int TANK_SLOTS = BackpackUpgrades.MAX_TANKS;

	public static final int PAGE_BUTTON = 100;
	public static final int TANK_CONFIG = 300;
	public static final int TANK_ACTIONS = 4;
	public static final int TANK_CLICK = 400;
	private static final int MIRROR_X = -1000;

	private final BackpackKind kind;
	private final BackpackPage page;
	private final @Nullable PlayerSlot<?> slot;
	private final @Nullable BlockPos pos;
	private final @Nullable UUID id;
	private final @Nullable BackpackStorage storage;
	private final Player player;

	private final int[] tankId = new int[TANK_SLOTS];
	private final int[] tankAmount = new int[TANK_SLOTS];
	private final int[] tankLock = new int[TANK_SLOTS];
	private int clientTankCount;
	private int clientTankCapacity;

	private @Nullable IItemHandler lockMirror;
	private @Nullable IItemHandler sharedUpgradeHandler;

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
		if (storage != null) {
			storage.onOpen(plInv.player);
			if (page == BackpackPage.OPEN) new BackpackOpenStorage(storage).relocateDisabledColumns(plInv.player);
		}
		for (int i = 0; i < TANK_SLOTS * 3 + 2; i++) {
			addDataSlot(DataSlot.forContainer(tankData(), i));
		}
		switch (page) {
			case OPEN -> addOpen();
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
				if (index < TANK_SLOTS * 2) {
					int tank = index / 2;
					return index % 2 == 0 ? readTankId(tank) : readTankAmount(tank);
				}
				if (index < TANK_SLOTS * 3) return readTankLock(index - TANK_SLOTS * 2);
				return index == TANK_SLOTS * 3 ? tankCount() : tankCapacity();
			}

			@Override
			public void set(int index, int value) {
				if (index < TANK_SLOTS * 2) {
					int tank = index / 2;
					if (index % 2 == 0) tankId[tank] = value;
					else tankAmount[tank] = value;
				} else if (index < TANK_SLOTS * 3) {
					tankLock[index - TANK_SLOTS * 2] = value;
				} else if (index == TANK_SLOTS * 3) {
					clientTankCount = value;
				} else {
					clientTankCapacity = value;
				}
			}

			@Override
			public int getCount() {
				return TANK_SLOTS * 3 + 2;
			}
		};
	}

	private int readTankId(int index) {
		FluidStack fluid = storage == null ? FluidStack.EMPTY : BackpackFluids.fluid(storage, index);
		return fluid.isEmpty() ? -1 : BuiltInRegistries.FLUID.getId(fluid.getFluid());
	}

	private int readTankAmount(int index) {
		return storage == null ? 0 : BackpackFluids.fluid(storage, index).getAmount();
	}

	private int readTankLock(int index) {
		FluidStack fluid = storage == null ? FluidStack.EMPTY : BackpackFluids.lock(storage, index);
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

	private BooleanSupplier stacking() {
		return () -> BackpackStacking.hasUpgrade(storage);
	}

	private IItemHandler sectionHandler(BackpackSection section) {
		return storage != null
				? new BackpackSectionHandler(BackpackSectionStorage.of(storage, section))
				: new ItemStackHandler(section.size);
	}

	private void addOpen() {
		addSharedUpgradeSlots("upgrade");
		addSection(BackpackSection.OPEN, page.comp(BackpackSection.OPEN),
				stack -> GLBackpacks.isValidContent(stack));
		addDollOverlay();
	}

	private void addSection(BackpackSection section, String comp, Predicate<ItemStack> pred) {
		IItemHandler handler = sectionHandler(section);
		MenuLayoutConfig.Rect r = getLayout().getComp(comp);
		boolean open = section == BackpackSection.OPEN;
		for (int row = 0; row < r.ry; row++) {
			for (int col = 0; col < r.rx; col++) {
				int i = col + row * r.rx;
				int x = r.x + col * r.w;
				int y = r.y + row * r.h;
				int slotIndex = i;
				BackpackSlot slot = new BackpackSlot(handler, i, x, y, pred, stacking()) {
					private boolean usable() {
						return !open || openEnabled(slotIndex);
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

	private boolean openEnabled(int index) {
		return BackpackOpenStorage.enabled(index, tankCount(), hasDollUpgrade());
	}

	public boolean hasDollUpgrade() {
		if (!player.level().isClientSide()) return BackpackUpgrades.hasDollUpgrade(storage);
		if (sharedUpgradeHandler == null) return false;
		for (int i = 0; i < UPGRADE_SIZE; i++) {
			if (sharedUpgradeHandler.getStackInSlot(i).is(GLItems.DOLL_UPGRADE.get())) return true;
		}
		return false;
	}

	private void addDollOverlay() {
		IItemHandler doll = sectionHandler(BackpackSection.DOLL);
		MenuLayoutConfig.Rect r = getLayout().getComp("doll");
		if (r.rx <= 0) return;
		for (int row = 0; row < r.ry; row++) {
			for (int col = 0; col < r.rx; col++) {
				int i = col + row * r.rx;
				int x = r.x + col * r.w;
				int y = r.y + row * r.h;
				addSlot(new BackpackSlot(doll, i, x, y, stack -> stack.getItem() instanceof DollItem) {
					@Override
					public boolean mayPlace(ItemStack stack) {
						return hasDollUpgrade() && super.mayPlace(stack);
					}

					@Override
					public boolean mayPickup(Player p) {
						return hasDollUpgrade() && super.mayPickup(p);
					}

					@Override
					public boolean isActive() {
						return hasDollUpgrade();
					}
				});
			}
		}
	}

	private void addSharedUpgradeSlots(String comp) {
		IItemHandler handler = storage != null
				? new BackpackSharedUpgradeHandler(new BackpackUpgrades(storage), player)
				: new ItemStackHandler(UPGRADE_SIZE);
		sharedUpgradeHandler = handler;
		MenuLayoutConfig.Rect r = getLayout().getComp(comp);
		for (int row = 0; row < r.ry; row++) {
			for (int col = 0; col < r.rx; col++) {
				int i = col + row * r.rx;
				int x = r.x + col * r.w;
				int y = r.y + row * r.h;
				if (handler instanceof BackpackSharedUpgradeHandler shared) {
					addSlot(new SharedUpgradeSlot(shared, i, x, y));
				} else {
					addSlot(new BackpackSlot(handler, i, x, y,
							stack -> stack.is(GLTagGen.BACKPACK_UPGRADE)));
				}
			}
		}
	}

	private void addUpgradePage() {
		addSharedUpgradeSlots("upgrade");
	}

	private void addGadget(Player player) {
		IItemHandler active = gadgetHandler(player, false);
		MenuLayoutConfig.Rect r = getLayout().getComp(page.comp(BackpackSection.UPGRADE));
		for (int row = 0; row < r.ry; row++) {
			for (int col = 0; col < r.rx; col++) {
				int i = col + row * r.rx;
				int x = r.x + col * r.w;
				int y = r.y + row * r.h;
				addSlot(new BackpackSlot(active, i, x, y, stack -> stack.is(GLTagGen.BACKPACK_GADGET)));
			}
		}
		IItemHandler fuel = gadgetHandler(player, true);
		MenuLayoutConfig.Rect rr = getLayout().getComp("reserved");
		for (int row = 0; row < rr.ry; row++) {
			for (int col = 0; col < rr.rx; col++) {
				int i = col + row * rr.rx;
				int x = rr.x + col * rr.w;
				int y = rr.y + row * rr.h;
				BackpackSlot slot = new BackpackSlot(fuel, i, x, y, stack -> mayPlaceReserved(i, stack)) {
					@Override
					public boolean mayPickup(Player p) {
						return isSlotUnlocked(i) && super.mayPickup(p);
					}

					@Override
					public boolean isActive() {
						return isSlotUnlocked(i);
					}
				};
				addSlot(slot);
			}
		}
	}

	private boolean mayPlaceReserved(int index, ItemStack stack) {
		return isSlotUnlocked(index) && stack.getBurnTime(null) > 0;
	}

	public boolean isSlotUnlocked(int index) {
		if (page != BackpackPage.GADGET || index < 0 || index >= GADGET_SIZE) return false;
		return getSlot(CONTENT_START + index).getItem().is(GLItems.IRON_DRAGONFLY.get());
	}

	private IItemHandler gadgetHandler(Player player, boolean reserved) {
		if (player.level().isClientSide()) return new ItemStackHandler(GADGET_SIZE);
		if (slot != null) {
			ItemStack stack = slot.getItem(player);
			if (!(stack.getItem() instanceof AbstractBackpackItem)) return new ItemStackHandler(GADGET_SIZE);
			return new BackpackUpgradeHandler(slot, player, id, reserved);
		}
		if (pos != null && player.level().getBlockEntity(pos) instanceof BackpackBlockEntity be) {
			return new BackpackUpgradeHandler(be, reserved);
		}
		return new ItemStackHandler(GADGET_SIZE);
	}

	private void addConsumable() {
		IItemHandler consumable = sectionHandler(BackpackSection.CONSUMABLE);
		lockMirror = storage != null
				? new BackpackLockHandler(new BackpackConsumableStorage(storage))
				: new ItemStackHandler(CONSUMABLE_SIZE);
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
		if (storage == null) {
			ItemStack lock = lockMirror == null ? ItemStack.EMPTY : lockMirror.getStackInSlot(index);
			return lock.isEmpty() || ItemStack.isSameItemSameComponents(lock, stack);
		}
		return new BackpackConsumableStorage(storage).canPlace(index, stack);
	}

	public BackpackKind getKind() {
		return kind;
	}

	public BackpackPage getPage() {
		return page;
	}

	public FluidStack getClientTank(int index) {
		if (index < 0 || index >= TANK_SLOTS) return FluidStack.EMPTY;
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

	private int contentEnd() {
		return switch (page) {
			case OPEN -> OPEN_END;
			case SECURED -> CONTENT_START + BackpackSection.SECURED.size;
			case GADGET -> RESERVED_START + GADGET_SIZE;
			case UPGRADE -> CONTENT_START + UPGRADE_SIZE;
			case CONSUMABLE -> MIRROR_START;
		};
	}

	private int upgradeIndexAt(int index) {
		if (index < CONTENT_START || index >= CONTENT_START + UPGRADE_SIZE) return -1;
		if (page == BackpackPage.UPGRADE || page == BackpackPage.OPEN) return index - CONTENT_START;
		return -1;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		boolean moved;
		if (index < PLAYER_SIZE) {
			if (page == BackpackPage.CONSUMABLE) {
				if (GLBackpacks.isConsumable(stack)) {
					moved = moveItemStackTo(stack, CONSUMABLE_START, MIRROR_START, false);
				} else {
					moved = false;
				}
			} else if (page == BackpackPage.OPEN) {
				if (stack.getItem() instanceof DollItem) {
					moved = moveItemStackTo(stack, OPEN_DOLL_START, OPEN_END, false);
				} else {
					moved = false;
				}
				if (!moved && !stack.isEmpty()) {
					moved = moveItemStackTo(stack, CONTENT_START, OPEN_DOLL_START, false);
				}
			} else {
				moved = moveItemStackTo(stack, CONTENT_START, contentEnd(), false);
			}
		} else if (index < contentEnd()) {
			if (!slot.mayPickup(player)) return ItemStack.EMPTY;
			int allowed = stack.getCount();
			int upgradeIndex = upgradeIndexAt(index);
			if (upgradeIndex >= 0 && storage != null) {
				allowed = Math.min(allowed, new BackpackUpgrades(storage).maxRemovable(upgradeIndex));
			}
			if (allowed <= 0) return ItemStack.EMPTY;
			ItemStack moving = stack.copyWithCount(allowed);
			moved = moveItemStackTo(moving, 0, PLAYER_SIZE, true);
			if (moved) slot.remove(allowed - moving.getCount());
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
		if (button >= TANK_CONFIG && button < TANK_CONFIG + TANK_SLOTS * TANK_ACTIONS) {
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
		if (button >= TANK_CLICK && button < TANK_CLICK + TANK_SLOTS) {
			if (page != BackpackPage.OPEN) return false;
			if (player.level().isClientSide()) return true;
			if (storage == null) return false;
			int index = button - TANK_CLICK;
			if (index >= BackpackFluids.tankCount(storage)) return false;
			return useTank(index, player);
		}
		if (button >= 0 && button < CONSUMABLE_SIZE) {
			if (player.level().isClientSide()) return true;
			if (page != BackpackPage.CONSUMABLE || storage == null) return false;
			new BackpackConsumableStorage(storage).toggleLock(button);
			broadcastChanges();
			return true;
		}
		return false;
	}

	private boolean useTank(int index, Player player) {
		ItemStack carried = getCarried();
		if (carried.isEmpty()) return false;
		FluidActionResult result = BackpackFluids.processContainer(storage, index, carried.copyWithCount(1), player);
		if (!result.isSuccess()) return false;
		ItemStack out = result.getResult();
		if (carried.getCount() <= 1) {
			setCarried(out);
		} else {
			ItemStack remain = carried.copy();
			remain.shrink(1);
			setCarried(remain);
			if (!out.isEmpty()) player.getInventory().placeItemBackInInventory(out);
		}
		broadcastChanges();
		return true;
	}

	private void tankAction(int index, int action) {
		if (storage == null) return;
		switch (action) {
			case 0 -> BackpackFluids.clearTank(storage, index);
			case 1 -> BackpackFluids.toggleLock(storage, index);
			case 2 -> BackpackFluids.swapTanks(storage, index, index - 1);
			case 3 -> BackpackFluids.swapTanks(storage, index, index + 1);
		}
	}

	private static class SharedUpgradeSlot extends BackpackSlot {

		private final BackpackSharedUpgradeHandler handler;
		private final int upgradeIndex;

		private SharedUpgradeSlot(BackpackSharedUpgradeHandler handler, int index, int x, int y) {
			super(handler, index, x, y, stack -> stack.is(GLTagGen.BACKPACK_UPGRADE));
			this.handler = handler;
			this.upgradeIndex = index;
		}

		@Override
		public boolean mayPickup(Player player) {
			return handler.maxRemovable(upgradeIndex) > 0 && super.mayPickup(player);
		}

		@Override
		public Optional<ItemStack> tryRemove(int count, int decrement, Player player) {
			int allowed = Math.min(count, handler.maxRemovable(upgradeIndex));
			if (allowed <= 0) return Optional.empty();
			return super.tryRemove(allowed, decrement, player);
		}

	}

	/**
	 * Inactive lock mirror: never drawn, never hit-tested, and a max size of zero keeps
	 * {@code moveItemStackTo}'s merge branch from writing into it.
	 */
	private static class LockSlot extends ItemHandlerCopySlot {

		private LockSlot(IItemHandler handler, int index, int x, int y) {
			super(handler, index, x, y);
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

		@Override
		public int getMaxStackSize(ItemStack stack) {
			return 0;
		}

	}

}
