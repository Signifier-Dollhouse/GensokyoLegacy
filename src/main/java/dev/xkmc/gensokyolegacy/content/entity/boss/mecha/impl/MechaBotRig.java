package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine.Move;
import net.minecraft.network.syncher.SynchedEntityData;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

/**
 * The mecha's GeckoLib rig: two controllers, the loop set, the one-shot vocabulary and the entity
 * event ids. State and one-shots are split because a controller plays one animation at a time; the
 * one-shot controller overlays the bones its clip moves and the loop resumes the rest.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public interface MechaBotRig extends MechaBotBaseImpl, GeoEntity {

	RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	RawAnimation HOVER = RawAnimation.begin().thenLoop("fly_front");
	RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	RawAnimation STRAFE_LEFT = RawAnimation.begin().thenLoop("fly_left");
	RawAnimation STRAFE_RIGHT = RawAnimation.begin().thenLoop("fly_right");
	RawAnimation RETREAT = RawAnimation.begin().thenLoop("fly_back");
	RawAnimation DASH_LOOP = RawAnimation.begin().thenLoop("fly_front");
	RawAnimation STUN_LOOP = RawAnimation.begin().thenLoop("wrong");

	String MAIN_CONTROLLER = "main";
	String ONE_SHOT_CONTROLLER = "one_shot";

	@Override
	default AnimatableInstanceCache getAnimatableInstanceCache() {
		return asMecha().animCache();
	}

	/**
	 * Server tick: release a held pose when its timer runs out, then play the first-phase takeoff.
	 */
	default void tickRig() {
		MechaBotEntity self = asMecha();
		if (self.holdUntil() > 0 && self.level().getGameTime() >= self.holdUntil()) {
			self.level().broadcastEntityEvent(self, self.stopEvent());
			self.setHold(0, (byte) 0);
		}
		if (!self.tookOff() && self.phase() < 2) {
			self.setTookOff(true);
			self.broadcastAnim(MechaBotAnim.TAKEOFF);
		}
	}

	/**
	 * Server mirror of the FSM for the debug overlay and the loop controller.
	 */
	default void syncDebug() {
		MechaBotEntity self = asMecha();
		SynchedEntityData data = entityData();
		data.set(MechaBotEntity.DATA_STAGE, (byte) self.state.stage().ordinal());
		data.set(MechaBotEntity.DATA_TIMER, self.state.timer());
		data.set(MechaBotEntity.DATA_DURATION, self.state.duration());
		data.set(MechaBotEntity.DATA_COOLDOWN, self.state.cooldown());
		data.set(MechaBotEntity.DATA_RETREAT, self.moveState().retreatTicks);
		data.set(MechaBotEntity.DATA_ACT_ENDED, self.state.actEnded());
	}

	default void syncMove() {
		entityData().set(MechaBotEntity.DATA_MOVE, (byte) asMecha().state.move().ordinal());
	}

	default void setLoop(MechaBotMovement.Loop loop) {
		entityData().set(MechaBotEntity.DATA_LOOP, (byte) loop.ordinal());
	}

	/**
	 * Plays an action and schedules only its own held pose for release.
	 */
	default void broadcastAnim(@Nullable MechaBotAnim anim) {
		MechaBotEntity self = asMecha();
		if (anim == null || self.level().isClientSide()) return;
		if (anim != MechaBotAnim.DEATH && !self.isAlive()) return;
		if (anim == MechaBotAnim.TAKEOFF && (self.state.move() != Move.IDLE
				|| self.holdUntil() > 0 || self.isStunned())) return;
		int ticks = anim.heldTicks();
		self.setHold(ticks > 0 ? self.level().getGameTime() + ticks : 0, anim.stopEvent());
		self.level().broadcastEntityEvent(self, anim.event());
	}

	/**
	 * Client-side half of {@code handleEntityEvent}; false leaves the event to vanilla.
	 */
	default boolean handleRigEvent(byte id) {
		MechaBotEntity self = asMecha();
		if (!self.level().isClientSide()) return false;
		MechaBotAnim stop = MechaBotAnim.byStopEvent(id);
		if (stop != null) {
			// 1.20.1 GeckoLib has no stopTriggeredAnim: the action controller clears the matching hold
			var controller = self.animCache().getManagerForId(self.getId())
					.getAnimationControllers().get(ONE_SHOT_CONTROLLER);
			if (controller instanceof MechaActionController<?> action) action.stop(stop);
			return true;
		}
		MechaBotAnim anim = MechaBotAnim.byEvent(id);
		if (anim == null) return false;
		var controller = self.animCache().getManagerForId(self.getId())
				.getAnimationControllers().get(ONE_SHOT_CONTROLLER);
		if (controller instanceof MechaActionController<?> action) action.play(anim);
		return true;
	}

	@Override
	default void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		MechaBotEntity self = asMecha();
		controllers.add(new AnimationController<>(self, MAIN_CONTROLLER, 5, this::mainController));
		controllers.add(new MechaActionController<>(self, ONE_SHOT_CONTROLLER));
	}

	default PlayState mainController(AnimationState<MechaBotEntity> event) {
		var moves = Move.values();
		Move move = moves[Math.min(entityData().get(MechaBotEntity.DATA_MOVE), moves.length - 1)];
		if (move == Move.STUN) return event.setAndContinue(STUN_LOOP);
		// the drop and the dash both ride the flight loop; neither has its own attack clip
		if (move == Move.SLAM || move == Move.DASH) return event.setAndContinue(DASH_LOOP);
		var loops = MechaBotMovement.Loop.values();
		MechaBotMovement.Loop loop = loops[Math.min(
				entityData().get(MechaBotEntity.DATA_LOOP), loops.length - 1)];
		return event.setAndContinue(switch (loop) {
			case WALK -> WALK;
			case STRAFE_LEFT -> STRAFE_LEFT;
			case STRAFE_RIGHT -> STRAFE_RIGHT;
			case RETREAT -> RETREAT;
			case IDLE -> IDLE;
			default -> HOVER;
		});
	}

}
