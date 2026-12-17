package dev.xkmc.gensokyolegacy.content.block.functional.backpack;

import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackKind;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackMenu;
import dev.xkmc.gensokyolegacy.content.item.backpack.BackpackPage;
import dev.xkmc.gensokyolegacy.content.item.backpack.KappaBackpackItemHandler;
import dev.xkmc.gensokyolegacy.init.registrate.GLMisc;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Kappa variant: opens the open-only menu and exposes open storage alone to automation.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
@SerialClass
public class KappaBackpackBlockEntity extends BackpackBlockEntity {

	public KappaBackpackBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Nullable
	@Override
	public IItemHandler getItemCap(@Nullable Direction dir) {
		if (level == null || level.isClientSide()) return null;
		MinecraftServer server = level.getServer();
		UUID uuid = getId();
		return server == null || uuid == null ? null : new KappaBackpackItemHandler(server, uuid);
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int wid, Inventory inv, Player player) {
		UUID uuid = getId();
		if (uuid == null) return null;
		return new BackpackMenu(GLMisc.NITORI_BACKPACK.get(), wid, inv, null, getBlockPos(), uuid,
				BackpackKind.KAPPA, BackpackPage.OPEN);
	}

}
