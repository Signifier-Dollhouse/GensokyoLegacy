package dev.xkmc.gensokyolegacy.content.block.functional.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackMagnet;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackFluidHandler;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackItemHandler;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackKind;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackMenu;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackPage;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackUpgradeData;
import dev.xkmc.gensokyolegacy.init.registrate.GLMisc;
import dev.xkmc.l2core.base.tile.BaseBlockEntity;
import dev.xkmc.l2modularblock.tile_api.TickableBlockEntity;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Stores the UUID, display name, the handle's own gadget rows and charge; the contents and shared
 * upgrades live in the backpack's saved data.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
@SerialClass
public class BackpackBlockEntity extends BaseBlockEntity implements MenuProvider, TickableBlockEntity {

	@SerialField
	private UUID id = Util.NIL_UUID;
	@SerialField
	private String name = "";
	@SerialField
	private ArrayList<ItemStack> upgrades = BackpackUpgradeData.blank();
	@SerialField
	private ArrayList<ItemStack> reserved = BackpackUpgradeData.blank();
	@SerialField
	private long power;
	@SerialField
	private long air;

	public BackpackBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void tick() {
		if (!(level instanceof ServerLevel sl)) return;
		UUID uuid = getId();
		MinecraftServer server = sl.getServer();
		if (uuid == null || server == null) return;
		BackpackStorage storage = BackpackStorage.resolve(server, uuid);
		BackpackMagnet.tick(sl, Vec3.atCenterOf(getBlockPos()), activeUpgrades(), storage);
	}

	@Nullable
	public UUID getId() {
		return Util.NIL_UUID.equals(id) ? null : id;
	}

	public String getName() {
		return name;
	}

	public void setIdentity(UUID id, String name) {
		this.id = id;
		this.name = name == null ? "" : name;
		setChanged();
	}

	public BackpackUpgradeData getUpgrades() {
		return new BackpackUpgradeData(upgrades, reserved);
	}

	public List<ItemStack> activeUpgrades() {
		return Collections.unmodifiableList(upgrades);
	}

	public ItemStack getUpgrade(int index) {
		return index >= 0 && index < upgrades.size() ? upgrades.get(index) : ItemStack.EMPTY;
	}

	public void setUpgrade(int index, ItemStack stack) {
		if (index < 0 || index >= BackpackUpgradeData.SIZE) return;
		while (upgrades.size() <= index) upgrades.add(ItemStack.EMPTY);
		if (stack == null || stack.isEmpty()) {
			upgrades.set(index, ItemStack.EMPTY);
		} else {
			stack.limitSize(64);
			upgrades.set(index, stack);
		}
		setChanged();
	}

	public ItemStack removeUpgrade(int index, int count) {
		ItemStack stack = getUpgrade(index);
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack ans = stack.split(Math.min(count, stack.getCount()));
		if (stack.isEmpty()) upgrades.set(index, ItemStack.EMPTY);
		setChanged();
		return ans;
	}

	public ItemStack removeUpgradeNoUpdate(int index) {
		ItemStack stack = getUpgrade(index);
		if (stack.isEmpty()) return ItemStack.EMPTY;
		upgrades.set(index, ItemStack.EMPTY);
		return stack;
	}

	public ItemStack getReserved(int index) {
		return index >= 0 && index < reserved.size() ? reserved.get(index) : ItemStack.EMPTY;
	}

	public void setReserved(int index, ItemStack stack) {
		if (index < 0 || index >= BackpackUpgradeData.SIZE) return;
		while (reserved.size() <= index) reserved.add(ItemStack.EMPTY);
		reserved.set(index, stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
		setChanged();
	}

	public ItemStack removeReserved(int index, int count) {
		ItemStack stack = getReserved(index);
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack ans = stack.split(Math.min(count, stack.getCount()));
		if (stack.isEmpty()) reserved.set(index, ItemStack.EMPTY);
		setChanged();
		return ans;
	}

	public ItemStack removeReservedNoUpdate(int index) {
		ItemStack stack = getReserved(index);
		if (stack.isEmpty()) return ItemStack.EMPTY;
		reserved.set(index, ItemStack.EMPTY);
		return stack;
	}

	public void setUpgrades(BackpackUpgradeData data) {
		upgrades = copyList(data.active());
		reserved = copyList(data.reserved());
		setChanged();
	}

	public long getPower() {
		return power;
	}

	public void setPower(long value) {
		power = value;
		setChanged();
	}

	public long getAir() {
		return air;
	}

	public void setAir(long value) {
		air = value;
		setChanged();
	}

	/**
	 * The component value is read-only, so its stacks must be copied before this block can mutate
	 * them through the upgrade page.
	 */
	private static ArrayList<ItemStack> copyList(List<ItemStack> list) {
		ArrayList<ItemStack> ans = new ArrayList<>(BackpackUpgradeData.SIZE);
		for (int i = 0; i < BackpackUpgradeData.SIZE; i++) {
			ItemStack stack = i < list.size() ? list.get(i) : ItemStack.EMPTY;
			ans.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
		}
		return ans;
	}

	@Nullable
	public IFluidHandler getFluidCap(@Nullable Direction dir) {
		if (level == null || level.isClientSide()) return null;
		MinecraftServer server = level.getServer();
		UUID uuid = getId();
		return server == null || uuid == null ? null : new BackpackFluidHandler(server, uuid);
	}

	@Nullable
	public IItemHandler getItemCap(@Nullable Direction dir) {
		if (level == null || level.isClientSide()) return null;
		MinecraftServer server = level.getServer();
		UUID uuid = getId();
		return server == null || uuid == null ? null : new BackpackItemHandler(server, uuid);
	}

	@Override
	public Component getDisplayName() {
		return name.isEmpty() ? getBlockState().getBlock().getName() : Component.literal(name);
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int wid, Inventory inv, Player player) {
		UUID uuid = getId();
		if (uuid == null) return null;
		return new BackpackMenu(GLMisc.NITORI_BACKPACK.get(), wid, inv, null, getBlockPos(), uuid,
				BackpackKind.NITORI, BackpackPage.OPEN);
	}

}
