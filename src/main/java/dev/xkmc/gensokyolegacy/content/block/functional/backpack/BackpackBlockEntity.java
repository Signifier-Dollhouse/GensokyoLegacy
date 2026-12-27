package dev.xkmc.gensokyolegacy.content.block.functional.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackMagnet;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackFluidHandler;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackItemHandler;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackKind;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackMenu;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackPage;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Stores the UUID, display name and charge; contents and shared upgrades live in the backpack's
 * saved data.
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
	private long power;
	@SerialField
	private boolean flightEnabled;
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
		BackpackMagnet.tick(sl, Vec3.atCenterOf(getBlockPos()), storage);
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

	public long getPower() {
		return power;
	}

	public void setPower(long value) {
		power = value;
		setChanged();
	}

	public boolean isFlightEnabled() {
		return flightEnabled;
	}

	public void setFlightEnabled(boolean value) {
		flightEnabled = value;
		setChanged();
	}

	public long getAir() {
		return air;
	}

	public void setAir(long value) {
		air = value;
		setChanged();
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
