package dev.xkmc.gensokyolegacy.content.item.backpack;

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

import java.util.Arrays;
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
	public static final int OPEN_STORAGE_START = CONTENT_START + UPGRADE_SIZE;
	public static final int OPEN_DOLL_START = OPEN_STORAGE_START + OPEN_SIZE;
	public static final int OPEN_END = OPEN_DOLL_START + DOLL_SIZE;
	public static final int OPEN_MIRROR_START = OPEN_END;
	public static final int OPEN_MIRROR_END = OPEN_MIRROR_START + OPEN_SIZE;
	public static final int TANK_SLOTS = BackpackUpgrades.MAX_TANKS;
	private static final int DATA_TANK_COUNT = TANK_SLOTS * 3;
	private static final int DATA_TANK_CAPACITY = DATA_TANK_COUNT + 1;
	private static final int DATA_STACKING = DATA_TANK_CAPACITY + 1;
	private static final int DATA_DOLL_OCCUPIED = DATA_STACKING + 1;
	private static final int DATA_OVERSIZED = DATA_DOLL_OCCUPIED + 1;
	private static final int DATA_SIZE = DATA_OVERSIZED + 1;

	public static final int PAGE_BUTTON = 100;
	public static final int OPEN_CONFIG = 200;
	public static final int OPEN_ACTIONS = 2;
	public static final int TANK_CONFIG = 300;
	public static final int TANK_ACTIONS = 2;
	public static final int TANK_MODE = 320;
	public static final int TANK_MODE_ACTIONS = 2;
	public static final int TANK_CLICK = 400;
	public static final int LOCK_ACTION = 0;
	public static final int DELETE_ACTION = 1;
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
	private boolean clientStacking;
	private boolean clientDollFlag;
	private boolean clientOversizeFlag;

	private @Nullable IItemHandler lockMirror;
	private @Nullable ClientUpgradeMirror clientUpgrades;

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
		for (int i = 0; i < DATA_SIZE; i++) {
			addDataSlot(DataSlot.forContainer(tankData(), i));
		}
		switch (page) {
			case OPEN -> addOpen();
			case SECURED -> addSection(BackpackSection.SECURED, page.comp(BackpackSection.SECURED),
					stack -> GLBackpacks.isValidContent(stack));
			case GADGET -> addGadget(plInv.player);
		}
	}

	/**
	 * Two synced ints per tank (fluid id and amount), the lock ids, tank count, shared capacity and
	 * the upgrade validation flags (stacking active, doll slots occupied, oversized content).
	 * On the server the getters read saved data; on the client the setters fill these fields.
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
				return switch (index) {
					case DATA_TANK_COUNT -> tankCount();
					case DATA_TANK_CAPACITY -> tankCapacity();
					case DATA_STACKING -> stackingFlag() ? 1 : 0;
					case DATA_DOLL_OCCUPIED -> dollOccupiedFlag() ? 1 : 0;
					case DATA_OVERSIZED -> oversizedFlag() ? 1 : 0;
					default -> 0;
				};
			}

			@Override
			public void set(int index, int value) {
				if (index < TANK_SLOTS * 2) {
					int tank = index / 2;
					if (index % 2 == 0) tankId[tank] = value;
					else tankAmount[tank] = value;
				} else if (index < TANK_SLOTS * 3) {
					tankLock[index - TANK_SLOTS * 2] = value;
				} else if (index == DATA_TANK_COUNT) {
					clientTankCount = value;
				} else if (index == DATA_TANK_CAPACITY) {
					clientTankCapacity = value;
				} else if (index == DATA_STACKING) {
					clientStacking = value != 0;
				} else if (index == DATA_DOLL_OCCUPIED) {
					clientDollFlag = value != 0;
				} else if (index == DATA_OVERSIZED) {
					clientOversizeFlag = value != 0;
				}
			}

			@Override
			public int getCount() {
				return DATA_SIZE;
			}
		};
	}

	private boolean stackingFlag() {
		return player.level().isClientSide() ? clientStacking : BackpackUpgrades.hasStacking(storage);
	}

	private boolean dollOccupiedFlag() {
		return player.level().isClientSide() ? clientDollFlag : BackpackUpgrades.dollOccupied(storage);
	}

	private boolean oversizedFlag() {
		return player.level().isClientSide() ? clientOversizeFlag : BackpackUpgrades.oversized(storage);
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
		return this::stackingEnabled;
	}

	private boolean stackingEnabled() {
		if (!player.level().isClientSide()) return BackpackStacking.hasUpgrade(storage);
		if (clientUpgrades != null) {
			for (int i = 0; i < UPGRADE_SIZE; i++) {
				if (clientUpgrades.getStackInSlot(i).is(GLItems.STACKING_UPGRADE.get())) return true;
			}
			return false;
		}
		return clientStacking;
	}

	private IItemHandler sectionHandler(BackpackSection section) {
		return storage != null
				? new BackpackSectionHandler(BackpackSectionStorage.of(storage, section))
				: new ItemStackHandler(section.size);
	}

	private void addOpen() {
		addSharedUpgradeSlots("upgrade");
		lockMirror = storage != null
				? new BackpackLockHandler(new BackpackOpenStorage(storage))
				: new ItemStackHandler(OPEN_SIZE);
		addSection(BackpackSection.OPEN, page.comp(BackpackSection.OPEN),
				stack -> GLBackpacks.isValidContent(stack));
		addDollOverlay();
		for (int i = 0; i < OPEN_SIZE; i++) {
			addSlot(new LockSlot(lockMirror, i, MIRROR_X, MIRROR_X));
		}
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
						return usable() && super.mayPlace(stack) && (!open || mayPlaceOpen(slotIndex, stack));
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

	private boolean mayPlaceOpen(int index, ItemStack stack) {
		ItemStack lock = lockMirror == null ? ItemStack.EMPTY : lockMirror.getStackInSlot(index);
		return lock.isEmpty() || ItemStack.isSameItemSameComponents(lock, stack);
	}

	public boolean hasDollUpgrade() {
		if (!player.level().isClientSide()) return BackpackUpgrades.hasDollUpgrade(storage);
		if (clientUpgrades == null) return false;
		for (int i = 0; i < UPGRADE_SIZE; i++) {
			if (clientUpgrades.getStackInSlot(i).is(GLItems.DOLL_UPGRADE.get())) return true;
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
		SharedUpgradeHandler handler;
		if (storage != null) {
			handler = new BackpackSharedUpgradeHandler(new BackpackUpgrades(storage), player);
		} else {
			ClientUpgradeMirror mirror = new ClientUpgradeMirror();
			clientUpgrades = mirror;
			handler = mirror;
		}
		MenuLayoutConfig.Rect r = getLayout().getComp(comp);
		for (int row = 0; row < r.ry; row++) {
			for (int col = 0; col < r.rx; col++) {
				int i = col + row * r.rx;
				int x = r.x + col * r.w;
				int y = r.y + row * r.h;
				addSlot(new SharedUpgradeSlot(handler, i, x, y));
			}
		}
	}

	private int maxRemovableUpgrade(int index) {
		if (storage != null) return new BackpackUpgrades(storage).maxRemovable(index);
		return clientUpgrades == null ? 0 : clientUpgrades.maxRemovable(index);
	}

	private boolean clientDollOccupied() {
		if (clientDollFlag) return true;
		if (page != BackpackPage.OPEN) return false;
		for (int i = OPEN_DOLL_START; i < OPEN_END; i++) {
			if (!slots.get(i).getItem().isEmpty()) return true;
		}
		return false;
	}

	private boolean clientOversized() {
		if (clientOversizeFlag) return true;
		int start;
		int end;
		switch (page) {
			case OPEN -> {
				start = OPEN_STORAGE_START;
				end = OPEN_DOLL_START;
			}
			case SECURED -> {
				start = CONTENT_START;
				end = CONTENT_START + BackpackSection.SECURED.size;
			}
			default -> {
				return false;
			}
		}
		for (int i = start; i < end; i++) {
			ItemStack stack = slots.get(i).getItem();
			if (!stack.isEmpty() && stack.getCount() > BackpackStacking.slotLimit(stack, false)) return true;
		}
		return false;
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

	public FluidStack getClientTankLock(int index) {
		if (index < 0 || index >= TANK_SLOTS) return FluidStack.EMPTY;
		int id = tankLock[index];
		if (id < 0) return FluidStack.EMPTY;
		Fluid fluid = BuiltInRegistries.FLUID.byId(id);
		return fluid == null ? FluidStack.EMPTY : new FluidStack(fluid, 1);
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
		};
	}

	private int upgradeIndexAt(int index) {
		if (index < CONTENT_START || index >= CONTENT_START + UPGRADE_SIZE) return -1;
		if (page == BackpackPage.OPEN) return index - CONTENT_START;
		return -1;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		ItemStack stack = slot.getItem();
		boolean moved;
		if (index < PLAYER_SIZE) {
			if (page == BackpackPage.OPEN) {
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
			if (upgradeIndex >= 0) {
				allowed = Math.min(allowed, maxRemovableUpgrade(upgradeIndex));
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
		if (button >= OPEN_CONFIG && button < OPEN_CONFIG + OPEN_SIZE * OPEN_ACTIONS) {
			if (page != BackpackPage.OPEN) return false;
			if (player.level().isClientSide()) return true;
			if (storage == null) return false;
			int index = (button - OPEN_CONFIG) / OPEN_ACTIONS;
			int action = (button - OPEN_CONFIG) % OPEN_ACTIONS;
			BackpackOpenStorage open = new BackpackOpenStorage(storage);
			if (!open.enabled(index)) return false;
			if (action == LOCK_ACTION) open.toggleLock(index);
			else if (action == DELETE_ACTION) open.clearSlot(index);
			else return false;
			broadcastChanges();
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
		if (button >= TANK_MODE && button < TANK_MODE + TANK_SLOTS * TANK_MODE_ACTIONS) {
			if (page != BackpackPage.OPEN) return false;
			if (player.level().isClientSide()) return true;
			if (storage == null) return false;
			int index = (button - TANK_MODE) / TANK_MODE_ACTIONS;
			int action = (button - TANK_MODE) % TANK_MODE_ACTIONS;
			if (index >= BackpackFluids.tankCount(storage)) return false;
			if (action == LOCK_ACTION) BackpackFluids.toggleLock(storage, index);
			else if (action == DELETE_ACTION) BackpackFluids.clearTank(storage, index);
			else return false;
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
			case 0 -> BackpackFluids.swapTanks(storage, index, index - 1);
			case 1 -> BackpackFluids.swapTanks(storage, index, index + 1);
		}
	}

	private class ClientUpgradeMirror implements SharedUpgradeHandler, BackpackUpgrades.View {

		private final ItemStack[] stacks = new ItemStack[UPGRADE_SIZE];

		private ClientUpgradeMirror() {
			Arrays.fill(stacks, ItemStack.EMPTY);
		}

		private ItemStack raw(int slot) {
			return slot >= 0 && slot < UPGRADE_SIZE ? stacks[slot] : ItemStack.EMPTY;
		}

		@Override
		public ItemStack get(int index) {
			ItemStack stack = raw(index);
			return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
		}

		@Override
		public int tankAmount(int index) {
			return index >= 0 && index < TANK_SLOTS ? BackpackMenu.this.tankAmount[index] : 0;
		}

		@Override
		public boolean dollOccupied() {
			return clientDollOccupied();
		}

		@Override
		public boolean oversized() {
			return clientOversized();
		}

		@Override
		public int getSlots() {
			return UPGRADE_SIZE;
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return get(slot);
		}

		@Override
		public void setStackInSlot(int slot, ItemStack stack) {
			if (slot < 0 || slot >= UPGRADE_SIZE) return;
			stacks[slot] = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
		}

		@Override
		public int getSlotLimit(int slot) {
			return slot >= 0 && slot < UPGRADE_SIZE ? 1 : 0;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return BackpackUpgrades.canPlace(this, slot, stack);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (stack == null || stack.isEmpty() || !isItemValid(slot, stack)) return stack;
			if (!raw(slot).isEmpty()) return stack;
			ItemStack next = stack.copyWithCount(1);
			if (!BackpackUpgrades.canSet(this, slot, next)) return stack;
			if (!simulate) setStackInSlot(slot, next);
			return stack.getCount() <= 1 ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - 1);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (amount <= 0) return ItemStack.EMPTY;
			ItemStack cur = get(slot);
			if (cur.isEmpty()) return ItemStack.EMPTY;
			int take = Math.min(amount, maxRemovable(slot));
			if (take <= 0) return ItemStack.EMPTY;
			take = Math.min(take, cur.getCount());
			if (simulate) return cur.copyWithCount(take);
			ItemStack remain = cur.copy();
			remain.shrink(take);
			setStackInSlot(slot, remain.isEmpty() ? ItemStack.EMPTY : remain);
			return cur.copyWithCount(take);
		}

		@Override
		public int maxRemovable(int slot) {
			return BackpackUpgrades.maxRemovable(this, slot);
		}

	}

	private static class SharedUpgradeSlot extends BackpackSlot {

		private final SharedUpgradeHandler handler;
		private final int upgradeIndex;

		private SharedUpgradeSlot(SharedUpgradeHandler handler, int index, int x, int y) {
			super(handler, index, x, y, stack -> stack.is(GLTagGen.BACKPACK_UPGRADE));
			this.handler = handler;
			this.upgradeIndex = index;
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public int getMaxStackSize(ItemStack stack) {
			return 1;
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
