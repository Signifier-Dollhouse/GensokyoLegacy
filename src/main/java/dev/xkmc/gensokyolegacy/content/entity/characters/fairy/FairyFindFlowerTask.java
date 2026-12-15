package dev.xkmc.gensokyolegacy.content.entity.characters.fairy;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.util.BrainUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A bare fairy's errand: gather flowers for a garland. Each attempt samples a handful of
 * surface columns in a 32 by 32 square around her, and the first flower it finds becomes a walk
 * target. Reaching it consumes the flower and counts toward {@link FairyGarlandModule}.
 * <p>
 * A long run without a flower falls back to bonemealing a grass block, which is the only way a
 * fairy in a bare field can make more flowers for herself. The heightmap is the whole search:
 * {@code MOTION_BLOCKING_NO_LEAVES} skips flowers, so the first free cell is where a flower
 * stands and the cell below it is the ground a grass block is found on.
 *
 * @see "doc/design/youkai/fairy_garland.md"
 */
public class FairyFindFlowerTask extends Behavior<PlainFairyEntity> {

	/**
	 * Half-width of the search square, in blocks: 32 by 32 total.
	 */
	private static final int RANGE = 16;
	/**
	 * A walk that has not arrived by then is given up on.
	 */
	private static final int WALK_TIMEOUT = 200;
	/**
	 * How close she has to be to reach the target. She hovers a block above the ground,
	 * so the vertical gap is part of the distance.
	 */
	private static final double REACH_SQR = 9.0;
	/**
	 * The {@code swing} clip runs 0.31s; the action lands a few ticks in, on the arm's way out.
	 */
	private static final int REACH_AHEAD_TICKS = 3;

	@Nullable
	private BlockPos target;
	private boolean bonemeal;
	private long reachedAt = -1;

	public FairyFindFlowerTask() {
		super(Map.of(
				MemoryModuleType.WALK_TARGET, MemoryStatus.VALUE_ABSENT,
				MemoryModuleType.LOOK_TARGET, MemoryStatus.REGISTERED
		), WALK_TIMEOUT, WALK_TIMEOUT);
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, PlainFairyEntity entity) {
		target = null;
		bonemeal = false;
		var module = entity.getModule(FairyGarlandModule.class).orElse(null);
		if (module == null || !module.maySearch()) return false;
		for (int i = 0; i < module.scanRate(); i++) {
			if (module.wantsGrass()) {
				BlockPos grass = sampleGrass(level, entity);
				if (grass != null) {
					target = grass;
					bonemeal = true;
					return true;
				}
			} else {
				BlockPos flower = sampleFlower(level, entity);
				if (flower != null) {
					target = flower;
					return true;
				}
			}
		}
		return false;
	}

	@Override
	protected void start(ServerLevel level, PlainFairyEntity entity, long gameTime) {
		reachedAt = -1;
		if (target == null) return;
		if (bonemeal) entity.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL));
		BrainUtils.setMemory(entity, MemoryModuleType.LOOK_TARGET, new BlockPosTracker(target));
		BrainUtils.setMemory(entity, MemoryModuleType.WALK_TARGET, new WalkTarget(walkPos(), 1f, 2));
	}

	@Override
	protected boolean canStillUse(ServerLevel level, PlainFairyEntity entity, long gameTime) {
		if (target == null || !level.isLoaded(target)) return false;
		if (bonemeal) {
			return level.getBlockState(target).is(Blocks.GRASS_BLOCK)
					&& level.getBlockState(target.above()).isAir();
		}
		return level.getBlockState(target).is(BlockTags.FLOWERS);
	}

	@Override
	protected void tick(ServerLevel level, PlainFairyEntity entity, long gameTime) {
		if (target == null) return;
		if (entity.distanceToSqr(Vec3.atCenterOf(walkPos())) > REACH_SQR) {
			reachedAt = -1;
			return;
		}
		BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET);
		entity.getNavigation().stop();
		if (reachedAt < 0) {
			reachedAt = gameTime;
			YoukaiAnim.USE_MAINHAND.play(entity);
			return;
		}
		if (gameTime - reachedAt < REACH_AHEAD_TICKS) return;
		if (bonemeal) useBonemeal(level, entity);
		else collectFlower(level, entity);
		target = null;
	}

	@Override
	protected void stop(ServerLevel level, PlainFairyEntity entity, long gameTime) {
		target = null;
		reachedAt = -1;
		if (bonemeal) entity.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		bonemeal = false;
		entity.getNavigation().stop();
		BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET);
		BrainUtils.clearMemory(entity, MemoryModuleType.LOOK_TARGET);
	}

	/**
	 * A flying path cannot end inside the solid grass block, so the walk stops in the air above
	 * it; a flower has no collision and is its own walk target.
	 */
	private BlockPos walkPos() {
		return bonemeal && target != null ? target.above() : target;
	}

	/**
	 * The flower is consumed rather than dropped: it becomes one of the flowers in her garland.
	 */
	private void collectFlower(ServerLevel level, PlainFairyEntity entity) {
		if (target == null) return;
		BlockState state = level.getBlockState(target);
		if (!state.is(BlockTags.FLOWERS)) return;
		if (!level.destroyBlock(target, false, entity)) return;
		// the upper half of a tall plant does not come down with the lower one
		BlockPos above = target.above();
		if (level.getBlockState(above).is(state.getBlock())) level.destroyBlock(above, false, entity);
		entity.getModule(FairyGarlandModule.class).ifPresent(FairyGarlandModule::onFlowerGathered);
	}

	private void useBonemeal(ServerLevel level, PlainFairyEntity entity) {
		if (target == null) return;
		// a fresh stack, not the one in her hand: the visual is cleared either way
		if (BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, target, null)) {
			level.levelEvent(1505, target, 15);
			entity.getModule(FairyGarlandModule.class).ifPresent(FairyGarlandModule::onBonemealUsed);
		}
		entity.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}

	@Nullable
	private static BlockPos sampleFlower(ServerLevel level, PlainFairyEntity entity) {
		BlockPos column = sampleColumn(entity);
		if (!level.isLoaded(column)) return null;
		// the first free cell above the ground: where a flower stands, since flowers are not heightmap blocks
		BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
		return level.getBlockState(pos).is(BlockTags.FLOWERS) ? pos : null;
	}

	@Nullable
	private static BlockPos sampleGrass(ServerLevel level, PlainFairyEntity entity) {
		BlockPos column = sampleColumn(entity);
		if (!level.isLoaded(column)) return null;
		// the ground itself, no step above the heightmap cell; bonemeal needs air over it
		BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).below();
		if (!level.getBlockState(pos).is(Blocks.GRASS_BLOCK)) return null;
		return level.getBlockState(pos.above()).isAir() ? pos : null;
	}

	private static BlockPos sampleColumn(PlainFairyEntity entity) {
		int x = Mth.floor(entity.getX()) + entity.getRandom().nextInt(RANGE * 2) - RANGE;
		int z = Mth.floor(entity.getZ()) + entity.getRandom().nextInt(RANGE * 2) - RANGE;
		return new BlockPos(x, entity.blockPosition().getY(), z);
	}

}
