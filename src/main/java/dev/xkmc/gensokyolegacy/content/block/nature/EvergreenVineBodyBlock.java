package dev.xkmc.gensokyolegacy.content.block.nature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import static dev.xkmc.gensokyolegacy.init.registrate.block.GLNaturalBlocks.EVERGREEN_VINE;

public class EvergreenVineBodyBlock extends Block {

	public EvergreenVineBodyBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
		if (direction == Direction.DOWN) {
			boolean vine = neighborState.getBlock() instanceof EvergreenVineHeadBlock
					|| neighborState.getBlock() instanceof EvergreenVineBodyBlock;
			if (!vine) {
				return EVERGREEN_VINE.getDefaultState();
			}
		}
		if (direction == Direction.UP && !state.canSurvive(level, pos)) {
			return Blocks.AIR.defaultBlockState();
		}
		return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
	}

	@Override
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockState above = level.getBlockState(pos.above());
		return above.isFaceSturdy(level, pos.above(), Direction.DOWN)
				|| above.getBlock() instanceof LeavesBlock
				|| above.getBlock() instanceof EvergreenVineHeadBlock
				|| above.getBlock() instanceof EvergreenVineBodyBlock;
	}
}
