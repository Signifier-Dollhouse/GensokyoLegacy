package dev.xkmc.gensokyolegacy.content.entity.behavior.task.core;

import dev.xkmc.gensokyolegacy.content.attachment.home.core.IHomeHolder;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.OneShot;
import net.minecraft.world.entity.ai.behavior.RandomStroll;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.ai.util.RandomPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Random walk target selection like vanilla {@link RandomStroll},
 * but roof positions are never chosen as the destination. Roofs stay valid nodes to path through.
 */
public class YoukaiStroll {

	private static final int RADIUS = 10;
	private static final int Y_RANGE = 7;

	public static OneShot<PathfinderMob> stroll(float speedModifier) {
		return BehaviorBuilder.create(
				builder -> builder.group(builder.absent(MemoryModuleType.WALK_TARGET))
						.apply(builder, walkTarget -> (level, mob, gameTime) -> {
							Optional<Vec3> target = Optional.ofNullable(getTargetPos(mob));
							walkTarget.setOrErase(target.map(pos -> new WalkTarget(pos, speedModifier, 0)));
							return true;
						})
		);
	}

	@Nullable
	private static Vec3 getTargetPos(PathfinderMob mob) {
		var roof = roofBound(mob);
		boolean restricted = GoalUtils.mobRestricted(mob, RADIUS);
		return RandomPos.generateRandomPos(mob, () -> {
			BlockPos dir = RandomPos.generateRandomDirection(mob.getRandom(), RADIUS, Y_RANGE);
			BlockPos toward = LandRandomPos.generateRandomPosTowardDirection(mob, RADIUS, restricted, dir);
			if (toward == null) return null;
			BlockPos pos = LandRandomPos.movePosUpOutOfSolid(mob, toward);
			if (pos == null || (roof != null && roof.isRoof(pos))) return null;
			return pos;
		});
	}

	/**
	 * Vanilla {@code DefaultRandomPos#getPosTowards}, rejecting roof destinations.
	 */
	@Nullable
	public static Vec3 getPosTowards(PathfinderMob mob, int radius, int yRange, Vec3 vectorPosition, double amplifier) {
		var roof = roofBound(mob);
		Vec3 delta = vectorPosition.subtract(mob.getX(), mob.getY(), mob.getZ());
		boolean restricted = GoalUtils.mobRestricted(mob, radius);
		return RandomPos.generateRandomPos(mob, () -> {
			BlockPos dir = RandomPos.generateRandomDirectionWithinRadians(
					mob.getRandom(), radius, yRange, 0, delta.x, delta.z, amplifier);
			if (dir == null) return null;
			BlockPos pos = randomPosTowardDirection(mob, radius, restricted, dir);
			if (pos == null || (roof != null && roof.isRoof(pos))) return null;
			return pos;
		});
	}

	@Nullable
	private static BlockPos randomPosTowardDirection(PathfinderMob mob, int radius, boolean restricted, BlockPos pos) {
		BlockPos ans = RandomPos.generateRandomPosTowardDirection(mob, radius, mob.getRandom(), pos);
		return !GoalUtils.isOutsideLimits(ans, mob)
				&& !GoalUtils.isRestricted(restricted, mob, ans)
				&& !GoalUtils.isNotStable(mob.getNavigation(), ans)
				&& !GoalUtils.hasMalus(mob, ans)
				? ans : null;
	}

	@Nullable
	private static IHomeHolder.RoofBound roofBound(PathfinderMob mob) {
		return mob instanceof YoukaiEntity youkai ? youkai.navCtrl.getRoofBound() : null;
	}

}
