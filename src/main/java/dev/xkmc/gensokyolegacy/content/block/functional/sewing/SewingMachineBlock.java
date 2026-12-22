package dev.xkmc.gensokyolegacy.content.block.functional.sewing;

import dev.xkmc.gensokyolegacy.content.block.deco.misc.TableDecoBlock;
import dev.xkmc.l2modularblock.mult.UseWithoutItemBlockMethod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The sewing machine on the magic table: a table decoration that opens its own 3x3 sewing menu.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class SewingMachineBlock extends TableDecoBlock implements UseWithoutItemBlockMethod {

	public SewingMachineBlock(VoxelShape[] shapes, int placementTurn) {
		super(shapes, placementTurn);
	}

	@Override
	public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide) return InteractionResult.SUCCESS;
		if (!(player instanceof ServerPlayer sp) || !(level.getBlockEntity(pos) instanceof SewingMachineBlockEntity be))
			return InteractionResult.PASS;
		NetworkHooks.openScreen(sp, be, buf -> buf.writeBlockPos(pos));
		return InteractionResult.SUCCESS;
	}

}
