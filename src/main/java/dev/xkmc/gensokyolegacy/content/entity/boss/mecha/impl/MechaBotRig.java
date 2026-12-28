package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine.Move;
import net.minecraft.network.syncher.SynchedEntityData;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.core.animation.RawAnimation;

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
			self.setHoldUntil(0);
			self.level().broadcastEntityEvent(self, MechaBotAnim.STOP_EVENT);
		}
		if (!self.tookOff() && self.phase() < 2) {
			self.setTookOff(true);
			self.broadcastHeld(MechaBotAnim.TAKEOFF);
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

	default void broadcastAnim(@Nullable MechaBotAnim anim) {
		MechaBotEntity self = asMecha();
		if (anim == null || self.level().isClientSide()) return;
		self.setHoldUntil(0);
		self.level().broadcastEntityEvent(self, anim.event());
	}

	/**
	 * Plays a held clip and releases it after its pose, so the loop can take its bones back.
	 */
	default void broadcastHeld(MechaBotAnim anim) {
		MechaBotEntity self = asMecha();
		if (anim == MechaBotAnim.TAKEOFF && (self.state.move().isMissile()
				|| self.state.move() == Move.LANDMINE || self.state.move() == Move.LANDMINE_GROUP)) return;
		broadcastAnim(anim);
		if (anim.heldTicks() > 0) self.setHoldUntil(self.level().getGameTime() + anim.heldTicks());
	}

	/**
	 * Client-side half of {@code handleEntityEvent}; false leaves the event to vanilla.
	 */
	default boolean handleRigEvent(byte id) {
		MechaBotEntity self = asMecha();
		if (!self.level().isClientSide()) return false;
		if (id == MechaBotAnim.STOP_EVENT) {
			// 1.20.1 GeckoLib has no stopTriggeredAnim: stop the controller and let it clear the trigger
			var controller = self.animCache().getManagerForId(self.getId())
					.getAnimationControllers().get(ONE_SHOT_CONTROLLER);
			if (controller != null) controller.stop();
			return true;
		}
		MechaBotAnim anim = MechaBotAnim.byEvent(id);
		if (anim == null) return false;
		var controller = self.animCache().getManagerForId(self.getId())
				.getAnimationControllers().get(ONE_SHOT_CONTROLLER);
		if (controller != null) {
			controller.transitionLength(anim.transitionTicks()).setAnimationSpeed(anim.speed());
			controller.tryTriggerAnimation(anim.name());
		}
		return true;
	}

	@Override
	default void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		MechaBotEntity self = asMecha();
		controllers.add(new AnimationController<>(self, MAIN_CONTROLLER, 5, this::mainController));
		var oneShot = new AnimationController<>(self, ONE_SHOT_CONTROLLER, 5,
				e -> e.getController().isPlayingTriggeredAnimation() ? PlayState.CONTINUE : PlayState.STOP) {
			@Override
			protected double adjustTick(double time) {
				if (transitionLength != 0 || !shouldResetTick) return super.adjustTick(time);
				if (animationState == State.RUNNING) {
					shouldResetTick = false;
				} else if (animationState == State.TRANSITIONING && !justStartedTransition && currentAnimation != null) {
					tickOffset += currentAnimation.animation().length() / getAnimationSpeed();
					shouldResetTick = false;
				}
				return super.adjustTick(time);
			}
		};
		for (var anim : MechaBotAnim.values()) {
			String[] clips = anim.clips();
			// GeckoLib would loop the last stage forever if it kept the sheet's loop flag.
			RawAnimation raw = RawAnimation.begin().thenPlay(clips[0]);
			if (anim == MechaBotAnim.MISSILE_P2_SUSTAIN_START) {
				for (int i = 0; i < MechaAnimTiming.SUSTAIN_CYCLES; i++)
					raw.then(clips[1], Animation.LoopType.PLAY_ONCE);
			} else if (clips.length == 2) {
				raw.thenLoop(clips[1]);
			}
			oneShot.triggerableAnim(anim.name(), raw);
		}
		controllers.add(oneShot.receiveTriggeredAnimations());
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
