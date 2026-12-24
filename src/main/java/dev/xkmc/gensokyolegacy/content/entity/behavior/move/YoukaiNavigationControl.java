package dev.xkmc.gensokyolegacy.content.entity.behavior.move;

import dev.xkmc.gensokyolegacy.content.attachment.home.core.IHomeHolder;
import dev.xkmc.gensokyolegacy.content.entity.behavior.module.HomeModule;
import dev.xkmc.gensokyolegacy.content.entity.behavior.module.VisitModule;
import dev.xkmc.gensokyolegacy.content.entity.youkai.SmartYoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiFlags;
import dev.xkmc.gensokyolegacy.init.registrate.GLBrains;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathFinder;
import org.jetbrains.annotations.Nullable;

public class YoukaiNavigationControl {

	private static final int GROUND_PROXIMITY = 2;

	private final YoukaiEntity self;
	private final CombatFlyingControl combat;
	private final NavigationDebugger debugger;
	private final ClimbMoveControl walkCtrl;
	private final FlyControl flyCtrl;
	private final Ground walkNav;
	private final Flying flyNav;

	private boolean isFlying = false;
	private int leaveGroundTick = 0;

	public YoukaiNavigationControl(YoukaiEntity self) {
		this.self = self;
		this.combat = new CombatFlyingControl(self);
		this.debugger = new NavigationDebugger(self);
		this.walkCtrl = new ClimbMoveControl(self);
		this.walkNav = new Ground(self, self.level());
		this.flyCtrl = new FlyControl(self, 10, false);
		this.flyNav = new Flying(self, self.level());
		self.setControl(walkCtrl, walkNav);
		markHuman();
	}

	public final void setFlying() {
		// Flight entry wakes: within one brain tick the new activity's behaviors start before
		// the old activity's stop, so a fight order issued while asleep must end sleep first.
		if (self.isSleeping()) {
			self.stopSleeping();
		}
		flyNav.tempFly = false;
		self.setNoGravity(true);
		self.setFlag(YoukaiFlags.FLYING, true);
		if (isFlying) return;
		self.getNavigation().stop();
		self.setControl(flyCtrl, flyNav);
		isFlying = true;
	}

	public final void setWalking() {
		flyNav.tempFly = false;
		self.setNoGravity(false);
		self.setFlag(YoukaiFlags.FLYING, false);
		if (!isFlying) return;
		self.getNavigation().stop();
		self.setYya(0);
		self.setXxa(0);
		self.setZza(0);
		self.setControl(walkCtrl, walkNav);
		isFlying = false;
		leaveGroundTick = 0;
	}

	public final boolean isFlying() {
		return isFlying;
	}

	/**
	 * Whether solid ground is within {@link #GROUND_PROXIMITY} blocks below the feet. Flying
	 * characters close to the ground should land and try ground navigation first.
	 */
	public boolean isCloseToGround() {
		if (self.onGround()) return true;
		BlockPos feet = self.blockPosition();
		var level = self.level();
		for (int i = 1; i <= GROUND_PROXIMITY; i++) {
			if (!level.getBlockState(feet.below(i)).isAir()) return true;
		}
		return false;
	}

	/**
	 * The roof bound of her home or visit host, resolved per random walk target selection so a
	 * changed binding or edited custom room is seen without stale state.
	 */
	@Nullable
	public IHomeHolder.RoofBound getRoofBound() {
		if (!(self.level() instanceof ServerLevel sl)) return null;
		var key = self.getModule(HomeModule.class).map(HomeModule::home).orElse(null);
		if (key == null) key = self.getModule(VisitModule.class).map(VisitModule::host).orElse(null);
		if (key == null || !key.dim().equals(sl.dimension().location())) return null;
		var home = IHomeHolder.of(sl, key);
		if (home == null || !home.isValid()) return null;
		return home.getRoofBound();
	}

	private boolean isCombatActivity() {
		if (self instanceof SmartYoukaiEntity smart) {
			var activity = smart.getActivity();
			return activity == Activity.FIGHT || activity == GLBrains.HUNT.get();
		}
		return self.isAggressive();
	}

	private boolean shouldLand() {
		return self.mayLand();
	}

	public void stopMoving() {
		walkCtrl.stop();
		flyCtrl.stop();
	}

	public void tickMove() {
		if (!isFlying) {
			if (self.onGround()) leaveGroundTick = 0;
			else leaveGroundTick++;
		}
		if (!self.onGround() && self.getDeltaMovement().y < 0.0D) {
			tickFalling();
		}
		LivingEntity target = self.getTarget();
		if (target != null && self.canAttack(target) && isFlying) {
			combat.tickCombatFlying(target);
		}
		if (target == null && !self.getNavigation().isDone()) {
			debugger.debugPath();
		}
	}

	private void tickFalling() {
		if (isFlying && flyNav.tempFly) return;
		if (!isFlying && !walkNav.isDone() && !walkNav.isStuck()) return;
		double fall = self.isAggressive() ? 0.6 : 0.8;
		self.setDeltaMovement(self.getDeltaMovement().multiply(1.0D, fall, 1.0D));
	}

	public void markHuman() {
		walkNav.setCanPassDoors(true);
		walkNav.setCanOpenDoors(true);
		walkNav.setCanFloat(true);

		flyNav.setCanFloat(true);
	}

	/**
	 * {@link PathNavigation} has no accuracy overload in 1.20.1, so the active navigation is picked here.
	 */
	public boolean moveTo(double x, double y, double z, int accuracy, double speed) {
		return isFlying ? flyNav.moveTo(x, y, z, accuracy, speed) : walkNav.moveTo(x, y, z, accuracy, speed);
	}

	public boolean moveTo(CompoundPath path, float speedModifier) {
		if (path.flying()) {
			if (!self.mayFly()) return false;
			if (!isFlying()) {
				setFlying();
				flyNav.tempFly = true;
			}
			flyNav.moveTo(path.path(), speedModifier);
			return true;
		} else {
			if (!isFlying()) {
				walkNav.moveTo(path.path(), speedModifier);
				return true;
			} else if (shouldLand() && isCloseToGround()) {
				setWalking();
				walkNav.moveTo(path.path(), speedModifier);
				return true;
			} else {
				// hovering: a walk route is still a good route, so follow it through the
				// flying navigation instead of refusing it - she would otherwise never move
				flyNav.moveTo(path.path(), speedModifier);
				return true;
			}
		}
	}

	/**
	 * The flying navigation, for callers that want to path somewhere themselves rather than
	 * through {@link #moveTo}. A hovering character has no walkable start node, so a route in the
	 * air is the only one that can get her anywhere.
	 */
	public Flying flying() {
		return flyNav;
	}

	@Nullable
	public CompoundPath getPath() {
		var path = self.getNavigation().getPath();
		if (path == null) return null;
		return new CompoundPath(isFlying(), path);
	}

	public class Ground extends GroundPathNavigation {

		public Ground(Mob mob, Level level) {
			super(mob, level);
		}

		public boolean moveTo(double x, double y, double z, int accuracy, double speed) {
			boolean ans = moveToDirect(x, y, z, accuracy, speed);
			if (path != null && path.canReach()) {
				if (ans) return true;
				if (!(isDone() || isStuck())) return false;
				if (!self.onGround() && leaveGroundTick < 20) return false;
			}
			if (!self.mayFly()) return false;
			setFlying();
			flyNav.tempFly = true;
			return flyNav.moveToDirect(x, y, z, accuracy, speed);
		}

		private boolean moveToDirect(double x, double y, double z, int accuracy, double speed) {
			return super.moveTo(createPath(x, y, z, accuracy), speed);
		}

		@Override
		public boolean moveTo(Entity entity, double speed) {
			boolean ans = super.moveTo(entity, speed);
			if (path != null && path.canReach()) {
				if (ans) return true;
				if (!(isDone() || isStuck())) return false;
				if (entity.onGround() && !self.onGround() && leaveGroundTick < 20) return false;
			}
			if (!self.mayFly()) return false;
			setFlying();
			flyNav.tempFly = true;
			return flyNav.moveToDirect(entity, speed);
		}

		@Override
		protected PathFinder createPathFinder(int maxVisitedNodes) {
			this.nodeEvaluator = new YoukaiWalkNodeEvaluator();
			this.nodeEvaluator.setCanPassDoors(true);
			return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
		}

		@Override
		public void tick() {
			super.tick();
		}

	}

	public class Flying extends FlyingPathNavigation {

		private boolean tempFly = false;

		public Flying(Mob mob, Level level) {
			super(mob, level);
		}

		public boolean moveTo(double x, double y, double z, int accuracy, double speed) {
			if (shouldLand() && isCloseToGround() && !isCombatActivity()) {
				setWalking();
				return walkNav.moveTo(x, y, z, accuracy, speed);
			}
			return moveToDirect(x, y, z, accuracy, speed);
		}

		@Override
		public boolean moveTo(Entity entity, double speed) {
			if (shouldLand() && isCloseToGround() && !isCombatActivity()) {
				setWalking();
				return walkNav.moveTo(entity, speed);
			}
			return super.moveTo(entity, speed);
		}

		private boolean moveToDirect(double x, double y, double z, int accuracy, double speed) {
			return super.moveTo(createPath(x, y, z, accuracy), speed);
		}

		private boolean moveToDirect(Entity entity, double speed) {
			return super.moveTo(entity, speed);
		}

		@Override
		public void tick() {
			super.tick();
			if (tempFly) {
				if (isDone() || isStuck()) {
					setWalking();
				}
			}
		}

		@Override
		protected PathFinder createPathFinder(int maxVisitedNodes) {
			this.nodeEvaluator = new YoukaiFlyNodeEvaluator();
			this.nodeEvaluator.setCanPassDoors(true);
			this.nodeEvaluator.setCanOpenDoors(true);
			return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
		}
	}

	public static class ClimbMoveControl extends MoveControl {

		public ClimbMoveControl(Mob mob) {
			super(mob);
		}

		public void stop() {
			operation = Operation.WAIT;
		}

		@Override
		public void tick() {
			boolean onLadder = mob.onClimbable();
			boolean tracking = operation == Operation.MOVE_TO || operation == Operation.JUMPING;
			boolean ascending = tracking && onLadder &&
					(wantedY > mob.getY() + 0.1 || (climbingShaft() && wantedY > mob.getY() - 0.5));
			if (!tracking || !onLadder) {
				super.tick();
				return;
			}
			if (ascending) {
				pressIntoLadder();
				// Vanilla MoveControl parks in JUMPING until the mob lands and never re-steers yaw
				// there; a ladder mob never lands, so reset to MOVE_TO each tick to re-steer.
				operation = Operation.MOVE_TO;
				mob.getJumpControl().jump();
				super.tick();
				return;
			}
			// Descending or stepping off at the same level: steer toward the target without
			// jumping, since vanilla MOVE_TO jumps every tick while the feet are in the ladder.
			double dx = wantedX - mob.getX();
			double dy = wantedY - mob.getY();
			double dz = wantedZ - mob.getZ();
			operation = Operation.WAIT;
			if (dx * dx + dy * dy + dz * dz < MoveControl.MIN_SPEED_SQR) {
				mob.setZza(0.0F);
				return;
			}
			float yaw = (float) (Mth.atan2(dz, dx) * 180.0F / Math.PI) - 90.0F;
			mob.setYRot(rotlerp(mob.getYRot(), yaw, 90.0F));
			mob.setSpeed((float) (speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED)));
		}

		/**
		 * While ascending, steer into the ladder face instead of the bare node center, or the mob
		 * jumps in place at the shaft base or drifts off the thin shape mid-climb and falls. Only
		 * above the target; side and top exits keep normal steering so the mob can step off.
		 */
		private void pressIntoLadder() {
			if (operation != Operation.MOVE_TO && operation != Operation.JUMPING) return;
			if (wantedY < mob.getY() + 0.5) return;
			BlockPos ladderPos = findLadderForClimb();
			if (ladderPos == null) return;
			BlockState ladder = mob.level().getBlockState(ladderPos);
			double tx = ladderPos.getX() + 0.5;
			double tz = ladderPos.getZ() + 0.5;
			if (ladder.getBlock() instanceof LadderBlock && ladder.hasProperty(LadderBlock.FACING)) {
				Direction wall = ladder.getValue(LadderBlock.FACING).getOpposite();
				tx += wall.getStepX() * 0.3;
				tz += wall.getStepZ() * 0.3;
			}
			setWantedPosition(tx, wantedY, tz, speedModifier);
		}

		/**
		 * Whether the active path is currently going up inside the mob's own shaft
		 * column. Navigation only advances a ladder node once the mob is 0.5 above it,
		 * so the climb must overdrive half a block past each node. A same-level side
		 * exit has its next node in an adjacent column instead, and must not overdrive,
		 * or the mob would overshoot above the exit while stepping off.
		 */
		private boolean climbingShaft() {
			var path = mob.getNavigation().getPath();
			if (path == null || path.isDone()) return false;
			BlockPos next = path.getNextNodePos();
			BlockPos cur = mob.blockPosition();
			return next.getX() == cur.getX() && next.getZ() == cur.getZ() && next.getY() >= cur.getY();
		}

		@Nullable
		private BlockPos findLadderForClimb() {
			if (mob.onClimbable()) {
				var last = mob.getLastClimbablePos();
				if (last.isPresent() && last.get().distManhattan(mob.blockPosition()) <= 2)
					return last.get();
			}
			// shaft entry from below: standing under the ladder, not yet touching it
			BlockPos feet = mob.blockPosition();
			for (int i = 0; i <= 2; i++) {
				BlockPos pos = feet.above(i);
				if (mob.level().getBlockState(pos).is(BlockTags.CLIMBABLE))
					return pos;
			}
			return null;
		}
	}

	public static class FlyControl extends FlyingMoveControl {

		public FlyControl(Mob mob, int maxTurn, boolean hovers) {
			super(mob, maxTurn, hovers);
		}

		public void stop() {
			operation = Operation.WAIT;
		}
	}

}
