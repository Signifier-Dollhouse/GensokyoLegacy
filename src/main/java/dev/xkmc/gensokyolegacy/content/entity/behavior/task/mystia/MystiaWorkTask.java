package dev.xkmc.gensokyolegacy.content.entity.behavior.task.mystia;

import dev.xkmc.gensokyolegacy.content.attachment.home.core.HomeBlockKind;
import dev.xkmc.gensokyolegacy.content.attachment.home.core.HomeSearchUtil;
import dev.xkmc.gensokyolegacy.content.attachment.party.core.PartySend;
import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillBlock;
import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillBlockEntity;
import dev.xkmc.gensokyolegacy.content.entity.behavior.task.home.AbstractHomeHolderTask;
import dev.xkmc.gensokyolegacy.content.entity.youkai.SmartYoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiFlags;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.gensokyolegacy.util.BrainUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Mystia's daily work: walk to a grill in her home, hold the working spot facing it, light it,
 * and restock empty slots with priced food. The work outfit and clip come on only once she is
 * actually at the grill.
 *
 * @see "doc/design/item/grill.md"
 */
public class MystiaWorkTask<E extends SmartYoukaiEntity> extends AbstractHomeHolderTask<E> {

	private static final int ARRIVE_TIMEOUT = 600;
	private static final int OFFER_INTERVAL = 40;
	private static final int NO_GRILL_DELAY = 200;

	@Nullable
	private BlockPos grill;
	@Nullable
	private BlockPos standPos;
	private List<BlockPos> grills = List.of();
	private long arriveAt;
	private long nextOffer;
	private long nextSearch;
	private boolean arrived;

	public MystiaWorkTask() {
		// Behavior's one-arg constructor caps a task at 60 ticks; work lasts the whole shift.
		super(Map.of(
				MemoryModuleType.WALK_TARGET, MemoryStatus.VALUE_ABSENT,
				MemoryModuleType.HOME, MemoryStatus.VALUE_PRESENT,
				MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_ABSENT,
				MemoryModuleType.LOOK_TARGET, MemoryStatus.REGISTERED
		), 0, Integer.MAX_VALUE - 1);
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
		if (level.getGameTime() < nextSearch) return false;
		if (!super.checkExtraStartConditions(level, entity)) return false;
		var homePos = BrainUtils.getMemory(entity, MemoryModuleType.HOME);
		if (homePos == null) return false;
		var seed = home.getBlockAround(HomeBlockKind.GRILL, homePos.pos());
		if (seed == null) {
			nextSearch = level.getGameTime() + NO_GRILL_DELAY;
			return false;
		}
		var group = HomeSearchUtil.collectConnected(level, seed, HomeBlockKind.GRILL, 2);
		if (group.isEmpty()) {
			nextSearch = level.getGameTime() + NO_GRILL_DELAY;
			return false;
		}
		var spot = workSpot(level, seed);
		if (spot == null) {
			nextSearch = level.getGameTime() + NO_GRILL_DELAY;
			return false;
		}
		grill = seed;
		grills = group;
		standPos = spot;
		return true;
	}

	/**
	 * The free block in front of the grill, where its own facing points. Falls back to any
	 * free standable block near the grill when the front is blocked.
	 */
	@Nullable
	private static BlockPos workSpot(ServerLevel level, BlockPos grill) {
		BlockState state = level.getBlockState(grill);
		Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
				? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
		var front = grill.relative(facing);
		if (PartySend.isStandable(level, front)) return front;
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			var pos = grill.relative(dir);
			if (PartySend.isStandable(level, pos)) return pos;
		}
		return null;
	}

	@Override
	protected void start(ServerLevel level, E entity, long gameTime) {
		entity.setFlag(YoukaiFlags.WORKING, false);
		BrainUtils.setMemory(entity, MemoryModuleType.WALK_TARGET,
				new WalkTarget(Vec3.atBottomCenterOf(standPos), 1, 0));
		arriveAt = gameTime + ARRIVE_TIMEOUT;
		nextOffer = 0;
		arrived = false;
	}

	@Override
	protected boolean canStillUse(ServerLevel level, E entity, long gameTime) {
		// Brain keeps running behaviors after an activity switch, so the shift end has to stop us.
		if (entity.getActivity() != Activity.WORK) return false;
		if (!home.isValid()) return false;
		if (grill == null || standPos == null) return false;
		if (!HomeBlockKind.GRILL.isValid(level, grill)) return false;
		if (!PartySend.isStandable(level, standPos)) return false;
		if (!arrived) {
			if (entity.blockPosition().equals(standPos) || gameTime > arriveAt) {
				stopWalk(entity);
				if (!entity.blockPosition().equals(standPos))
					entity.teleportTo(standPos.getX() + 0.5, standPos.getY(), standPos.getZ() + 0.5);
				arrive(level, entity, gameTime);
			} else if (BrainUtils.getMemory(entity, MemoryModuleType.WALK_TARGET) == null) {
				BrainUtils.setMemory(entity, MemoryModuleType.WALK_TARGET,
						new WalkTarget(Vec3.atBottomCenterOf(standPos), 1, 0));
			}
			return true;
		}
		holdWorkSpot(entity);
		faceGrill(entity);
		if (gameTime >= nextOffer) {
			nextOffer = gameTime + OFFER_INTERVAL;
			restock(level, entity);
		}
		return true;
	}

	private void arrive(ServerLevel level, E entity, long gameTime) {
		arrived = true;
		nextOffer = gameTime + OFFER_INTERVAL;
		entity.setFlag(YoukaiFlags.WORKING, true);
		for (var pos : grills) GrillBlock.setLit(level, pos, true);
	}

	/**
	 * Keep her on the working block, so a shove cannot drift her away from the grill.
	 */
	private void holdWorkSpot(SmartYoukaiEntity entity) {
		if (standPos == null) return;
		var at = Vec3.atBottomCenterOf(standPos);
		entity.setDeltaMovement(Vec3.ZERO);
		if (entity.position().distanceToSqr(at) > 1e-4) entity.setPos(at.x, at.y, at.z);
	}

	/**
	 * Keep her turned to the grill she works at. The body is set directly because a look target
	 * only turns the head.
	 */
	private void faceGrill(SmartYoukaiEntity entity) {
		if (grill == null) return;
		float yaw = (float) (Mth.atan2(grill.getZ() + 0.5 - entity.getZ(),
				grill.getX() + 0.5 - entity.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		entity.setYRot(yaw);
		entity.setYBodyRot(yaw);
		BrainUtils.setMemory(entity, MemoryModuleType.LOOK_TARGET, new BlockPosTracker(grill));
	}

	/**
	 * Put one priced offer in every grill slot that is still empty, from the configured price
	 * list. A random entry per slot keeps the two grills from looking identical.
	 */
	private void restock(ServerLevel level, E entity) {
		var prices = GLMeta.MYSTIA_GRILL_PRICE.getAll(level.registryAccess()).toList();
		if (prices.isEmpty()) return;
		boolean placed = false;
		for (var pos : grills) {
			if (!(level.getBlockEntity(pos) instanceof GrillBlockEntity be)) continue;
			for (int slot = 0; slot < GrillBlockEntity.SLOTS; slot++) {
				if (!be.stacks[slot].isEmpty()) continue;
				var price = prices.get(level.getRandom().nextInt(prices.size()));
				if (!be.placeOffer(slot, new ItemStack(price.getFirst().value()), price.getSecond())) continue;
				placed = true;
			}
		}
		if (placed) {
			entity.swing(InteractionHand.MAIN_HAND);
			YoukaiAnim.USE_MAINHAND.play(entity);
		}
	}

	private static void stopWalk(SmartYoukaiEntity entity) {
		BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET);
		BrainUtils.clearMemory(entity, MemoryModuleType.LOOK_TARGET);
		entity.getNavigation().stop();
	}

	@Override
	protected void stop(ServerLevel level, E entity, long gameTime) {
		if (arrived) {
			entity.setFlag(YoukaiFlags.WORKING, false);
			for (var pos : grills) GrillBlock.setLit(level, pos, false);
		}
		stopWalk(entity);
		nextSearch = gameTime + NO_GRILL_DELAY;
		grill = null;
		standPos = null;
		grills = List.of();
		arriveAt = 0;
		nextOffer = 0;
		arrived = false;
		super.stop(level, entity, gameTime);
	}

}
