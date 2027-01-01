package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine.Move;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine.Stage;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaConst;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Flight, landing and attack movement: the hover height bands, distance keeping, melee approach,
 * slam dive and forcefield dash. State lives in {@link MechaBotMoveState}.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public interface MechaBotMovement extends MechaBotBaseImpl {

	double HOVER_SPEED = 0.12, WALK_SPEED = 0.18, STOP_APPROACH = 3.5;
	double HOVER_SCAN = 16;
	double LAND_RANGE_P12 = 5, FLY_RANGE_P12 = 7;
	double LAND_RANGE_P3 = 9, FLY_RANGE_P3 = 12;
	double MELEE_MIN = 3.5, MELEE_MID = 3.7, MELEE_MAX = 4;
	double RANGED_MIN = 11, RANGED_MID = 12, RANGED_MAX = 13;
	double HOVER_MIN_P1 = 3, HOVER_MID_P1 = 4, HOVER_MAX_P1 = 5;
	double HOVER_MIN_P2 = 2, HOVER_MID_P2 = 2.5, HOVER_MAX_P2 = 3;

	enum Loop {
		HOVER, WALK, STRAFE_LEFT, STRAFE_RIGHT, RETREAT, IDLE
	}

	/**
	 * Vanilla air friction would shave 9% off every slam/dash tick, so bypass it for those moves.
	 */
	default boolean discardsFriction() {
		Move move = asMecha().state.move();
		return move == Move.SLAM || move == Move.DASH;
	}

	default void moveForState() {
		MechaBotEntity self = asMecha();
		MechaBotMoveState move = self.moveState();
		LivingEntity target = self.getTarget();
		updateLandMode(target);
		move.hoverBase = Math.max(groundBelow(),
				target == null ? Double.NEGATIVE_INFINITY : target.getY());
		if (move.retreatTicks > 0 && !self.isStunned()) {
			move.retreatTicks--;
			retreatFrom(target);
			return;
		}
		self.state.move().handler.motion(self.state, self, target);
	}

	/**
	 * Hysteresis: close in to land at 5/9 blocks, take off again once the player is past 7/12 (phases 1-2 / 3).
	 */
	private void updateLandMode(@Nullable LivingEntity target) {
		MechaBotMoveState move = asMecha().moveState();
		if (target == null) {
			move.landMode = false;
			return;
		}
		boolean p3 = asMecha().phase() == 2;
		double landRange = p3 ? LAND_RANGE_P3 : LAND_RANGE_P12;
		double flyRange = p3 ? FLY_RANGE_P3 : FLY_RANGE_P12;
		double dist = asMecha().distanceTo(target);
		if (move.landMode && dist > flyRange) move.landMode = false;
		else if (!move.landMode && dist <= landRange) move.landMode = true;
	}

	/**
	 * Called after a swing: back off to restore the range the melee closed.
	 */
	default void retreatAfterMelee(int ticks) {
		MechaBotMoveState move = asMecha().moveState();
		move.retreatTicks = ticks;
		move.retreatTotal = ticks;
	}

	default boolean isRetreating() {
		return asMecha().moveState().retreatTicks > 0;
	}

	/**
	 * True once at least half of the current retreat has elapsed.
	 */
	default boolean retreatHalfway() {
		MechaBotMoveState move = asMecha().moveState();
		return move.retreatTicks > 0 && move.retreatTicks * 2 <= move.retreatTotal;
	}

	private void retreatFrom(@Nullable LivingEntity target) {
		MechaBotEntity self = asMecha();
		if (target == null) {
			hoverStill();
			return;
		}
		Vec3 diff = self.position().subtract(target.position());
		double flat = Math.max(Math.hypot(diff.x, diff.z), 0.001);
		boolean walking = self.moveState().landMode && self.onGround() && !self.isNoGravity();
		double speed = walking ? WALK_SPEED : HOVER_SPEED;
		double dx = diff.x / flat * speed, dz = diff.z / flat * speed;
		if (walking) {
			self.setDeltaMovement(dx, self.getDeltaMovement().y, dz);
			self.setLoop(Loop.WALK);
		} else {
			hoverWith(dx, dz, 0.12);
			self.setLoop(Loop.RETREAT);
		}
	}

	default void hoverToward(@Nullable Vec3 target) {
		hover(target, HOVER_SPEED, 0.12);
	}

	default void hoverStill() {
		hover(null, 0, 0.12);
	}

	/**
	 * Range bands: melee while landed, ranged while flying; retreat past min, advance past max,
	 * hold at mid.
	 */
	default void moveIdle(@Nullable LivingEntity target) {
		MechaBotEntity self = asMecha();
		MechaBotMoveState move = self.moveState();
		if (target == null) {
			hover(null, HOVER_SPEED, 0.12);
			self.setLoop(Loop.HOVER);
			return;
		}
		double dist = self.distanceTo(target);
		boolean melee = move.landMode && !isRetreating();
		double min = melee ? MELEE_MIN : RANGED_MIN;
		double mid = melee ? MELEE_MID : RANGED_MID;
		double max = melee ? MELEE_MAX : RANGED_MAX;
		if (dist < min) move.keepMode = MechaBotMoveState.KeepMode.RETREAT;
		else if (dist > max) move.keepMode = MechaBotMoveState.KeepMode.APPROACH;
		else if (move.keepMode == MechaBotMoveState.KeepMode.RETREAT && dist >= mid)
			move.keepMode = MechaBotMoveState.KeepMode.NONE;
		else if (move.keepMode == MechaBotMoveState.KeepMode.APPROACH && dist <= mid)
			move.keepMode = MechaBotMoveState.KeepMode.NONE;

		Vec3 diff = target.position().subtract(self.position());
		double flat = Math.max(Math.hypot(diff.x, diff.z), 0.001);
		double fx = diff.x / flat, fz = diff.z / flat;
		double dirX = 0, dirZ = 0;
		if (move.keepMode == MechaBotMoveState.KeepMode.APPROACH) {
			dirX = fx;
			dirZ = fz;
		} else if (move.keepMode == MechaBotMoveState.KeepMode.RETREAT) {
			dirX = -fx;
			dirZ = -fz;
		}

		if (melee) {
			// land when the ground matches the player's level, else just descend toward it
			if (canLandAt(target)) {
				self.setNoGravity(false);
				double speed = self.onGround() ? WALK_SPEED : HOVER_SPEED;
				double dy = self.onGround() ? 0 : Math.min(self.getDeltaMovement().y, -0.25);
				self.setDeltaMovement(dirX * speed, dy, dirZ * speed);
				self.setLoop(self.onGround() ? Loop.WALK : Loop.HOVER);
			} else {
				if (!self.isNoGravity()) self.broadcastHeld(MechaBotAnim.TAKEOFF);
				self.setNoGravity(true);
				double dy = Mth.clamp((target.getY() + 1.5 - self.getY()) * 0.2, -0.25, 0.25);
				self.setDeltaMovement(dirX * HOVER_SPEED, dy, dirZ * HOVER_SPEED);
				self.setLoop(move.keepMode == MechaBotMoveState.KeepMode.RETREAT ? Loop.RETREAT : Loop.HOVER);
			}
			return;
		}
		if (!self.isNoGravity()) self.broadcastHeld(MechaBotAnim.TAKEOFF);
		hoverWith(dirX * HOVER_SPEED, dirZ * HOVER_SPEED, 0.12);
		self.setLoop(move.keepMode == MechaBotMoveState.KeepMode.RETREAT ? Loop.RETREAT : Loop.HOVER);
	}

	private double groundBelow() {
		MechaBotEntity self = asMecha();
		var hit = self.level().clip(new ClipContext(self.position(), self.position().add(0, -HOVER_SCAN, 0),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, self));
		return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().y : self.getY() - HOVER_SCAN;
	}

	private void hover(@Nullable Vec3 target, double speed, double stiffness) {
		MechaBotEntity self = asMecha();
		double dx = 0, dz = 0;
		if (target != null) {
			Vec3 diff = target.subtract(self.position());
			double len = Math.hypot(diff.x, diff.z);
			if (len > STOP_APPROACH) {
				dx = diff.x / len * speed;
				dz = diff.z / len * speed;
			}
		}
		hoverWith(dx, dz, stiffness);
	}

	private void hoverWith(double dx, double dz, double stiffness) {
		MechaBotEntity self = asMecha();
		MechaBotMoveState move = self.moveState();
		if (!self.isNoGravity()) self.setNoGravity(true);
		boolean first = self.phase() == 0;
		double min = first ? HOVER_MIN_P1 : HOVER_MIN_P2;
		double mid = first ? HOVER_MID_P1 : HOVER_MID_P2;
		double max = first ? HOVER_MAX_P1 : HOVER_MAX_P2;
		double y = self.getY() - move.hoverBase;
		if (y < min) move.heightMode = MechaBotMoveState.HeightMode.RISE;
		else if (y > max) move.heightMode = MechaBotMoveState.HeightMode.FALL;
		else if (move.heightMode == MechaBotMoveState.HeightMode.RISE && y >= mid)
			move.heightMode = MechaBotMoveState.HeightMode.HOLD;
		else if (move.heightMode == MechaBotMoveState.HeightMode.FALL && y <= mid)
			move.heightMode = MechaBotMoveState.HeightMode.HOLD;
		double dy = switch (move.heightMode) {
			case RISE -> 0.15;
			case FALL -> -0.15;
			default -> Mth.clamp((mid - y) * stiffness, -0.1, 0.1);
		};
		self.setDeltaMovement(dx, dy, dz);
	}

	/**
	 * The ground under the bot has to match the player's level before a landing is committed.
	 */
	default boolean canLandAt(LivingEntity target) {
		return Math.abs(groundBelow() - target.getY()) <= 2;
	}

	/**
	 * Approach the target: land when its ground level matches, otherwise only descend toward it.
	 */
	default void approachStep(@Nullable LivingEntity target) {
		MechaBotEntity self = asMecha();
		if (target == null) {
			hoverStill();
			return;
		}
		Vec3 diff = target.position().subtract(self.position());
		double flat = Math.max(Math.hypot(diff.x, diff.z), 0.001);
		// within the stopping range the bot keeps its altitude work but no longer closes in
		double dx = flat > STOP_APPROACH ? diff.x / flat * HOVER_SPEED : 0;
		double dz = flat > STOP_APPROACH ? diff.z / flat * HOVER_SPEED : 0;
		if (self.moveState().landMode && canLandAt(target)) {
			self.setNoGravity(false);
			double dy = self.onGround() ? 0 : Math.min(self.getDeltaMovement().y, -0.25);
			self.setDeltaMovement(dx, dy, dz);
			self.setLoop(self.onGround() ? Loop.WALK : Loop.HOVER);
		} else {
			if (!self.isNoGravity()) self.broadcastHeld(MechaBotAnim.TAKEOFF);
			self.setNoGravity(true);
			double dy = Mth.clamp((target.getY() + 1.5 - self.getY()) * 0.2, -0.25, 0.25);
			self.setDeltaMovement(dx, dy, dz);
			self.setLoop(Loop.HOVER);
		}
	}

	/**
	 * True once the bot has come down far enough to swing at this target.
	 */
	default boolean meleeReady(LivingEntity target) {
		return Math.abs(asMecha().getY() - target.getY()) <= 2;
	}

	default void meleeStep(@Nullable LivingEntity target) {
		MechaBotEntity self = asMecha();
		if (self.state.stage() == Stage.ACT) {
			if (self.isNoGravity()) self.setNoGravity(false);
			self.setDeltaMovement(0, 0, 0);
			return;
		}
		approachStep(target);
	}

	/**
	 * Flat distance at which the slam stops chasing and drops onto the target.
	 */
	default boolean slamDiveRange(LivingEntity target) {
		Vec3 to = target.position().subtract(asMecha().position());
		return Math.hypot(to.x, to.z) <= MechaConst.SLAM_DIVE_RANGE;
	}

	default void resetSlamDive() {
		MechaBotMoveState move = asMecha().moveState();
		move.slamFallSpeed = 0;
		move.slamPause = 0;
		move.slamAim = null;
	}

	default boolean slamLocked() {
		return asMecha().moveState().slamAim != null;
	}

	default void slamStep(@Nullable LivingEntity target) {
		MechaBotEntity self = asMecha();
		MechaBotMoveState move = self.moveState();
		if (!self.isNoGravity()) self.setNoGravity(true);
		self.grantOverspeed(self.state.timer() + 2);
		Stage stage = self.state.stage();
		if (stage != Stage.ACT || target == null) {
			resetSlamDive();
			hover(target == null ? null : target.position(), HOVER_SPEED, 0.12);
			return;
		}
		if (move.slamAim == null) {
			if (!slamDiveRange(target)) {
				move.slamPause = 0;
				Vec3 aim = target.position().add(0, MechaConst.SLAM_AIM_HEIGHT, 0).subtract(self.position());
				double len = Math.max(aim.length(), 0.001);
				self.setDeltaMovement(aim.scale(Math.min(MechaConst.SLAM_SPEED, len) / len));
				return;
			}
			// lock the aim point so the hover delay cannot track the player
			move.slamAim = target.position();
			move.slamPause = 0;
		}
		// pause over the locked point before dropping, longer in earlier phases
		int pause = MechaConst.SLAM_PAUSE_TICKS[Math.min(self.phase(), 2)];
		if (move.slamPause < pause) {
			move.slamPause++;
			self.setDeltaMovement(Vec3.ZERO);
			return;
		}
		Vec3 aim = move.slamAim.add(0, MechaConst.SLAM_AIM_HEIGHT, 0).subtract(self.position());
		double len = Math.max(aim.length(), 0.001);
		Vec3 v = aim.scale(Math.min(MechaConst.SLAM_SPEED, len) / len);
		move.slamFallSpeed = move.slamFallSpeed <= 0 ? MechaConst.SLAM_DIVE_START
				: Math.min(MechaConst.SLAM_DIVE_MAX, move.slamFallSpeed + MechaConst.SLAM_DIVE_ACCEL);
		v = new Vec3(v.x * MechaConst.SLAM_DIVE_HORIZONTAL, -move.slamFallSpeed,
				v.z * MechaConst.SLAM_DIVE_HORIZONTAL);
		self.setDeltaMovement(v);
	}

	default void clearDashDirection() {
		asMecha().moveState().dashDir = null;
	}

	default void dashStep(@Nullable LivingEntity target) {
		MechaBotEntity self = asMecha();
		MechaBotMoveState move = self.moveState();
		self.grantOverspeed(self.state.timer() + 2);
		if (self.state.stage() != Stage.ACT || target == null) {
			approachStep(target);
			return;
		}
		self.setNoGravity(false);
		if (move.dashDir == null) {
			Vec3 aim = target.getEyePosition().subtract(self.getEyePosition());
			double len = Math.max(aim.length(), 0.001);
			move.dashDir = aim.scale(MechaConst.DASH_SPEED / len);
		}
		breakDashBlocks(move.dashDir);
		self.setDeltaMovement(move.dashDir);
	}

	/**
	 * Clear the swept lane ahead of the dash; block explosion resistance above the cap survives.
	 * The sweep is horizontal: y stays within the bot's current bounding box.
	 */
	private void breakDashBlocks(Vec3 dir) {
		MechaBotEntity self = asMecha();
		AABB bb = self.getBoundingBox();
		AABB box = bb.expandTowards(dir.scale(1)).inflate(0.05, 0, 0.05);
		int minX = Mth.floor(box.minX), minY = Mth.floor(bb.minY), minZ = Mth.floor(box.minZ);
		int maxX = Mth.floor(box.maxX), maxY = Mth.floor(bb.maxY), maxZ = Mth.floor(box.maxZ);
		for (int x = minX; x <= maxX; x++) {
			for (int y = minY; y <= maxY; y++) {
				for (int z = minZ; z <= maxZ; z++) {
					BlockPos pos = new BlockPos(x, y, z);
					BlockState state = self.level().getBlockState(pos);
					if (state.isAir()) continue;
					if (state.getBlock().getExplosionResistance() > MechaConst.DASH_BREAK_RESISTANCE) continue;
					self.level().destroyBlock(pos, true, self);
				}
			}
		}
	}

}
