package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.Animation.LoopType;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.Collection;

public final class MechaActionController<T extends GeoAnimatable> extends AnimationController<T> {

	private final MechaPoseBlender blender = new MechaPoseBlender();
	private @Nullable MechaBotAnim action;

	public MechaActionController(T bot, String name) {
		super(bot, name, 0, state -> PlayState.STOP);
		for (var anim : MechaBotAnim.values()) {
			String[] clips = anim.clips();
			// GeckoLib would loop the last stage forever if it kept the sheet's loop flag.
			RawAnimation raw = switch (anim) {
				case LANDMINE_START, LANDMINE_START_FAST, LANDMINE, MELEE_ATTACK ->
						RawAnimation.begin().thenPlayAndHold(clips[0]);
				case STUN_START -> RawAnimation.begin().then(clips[0], LoopType.PLAY_ONCE);
				default -> RawAnimation.begin().thenPlay(clips[0]);
			};
			if (anim == MechaBotAnim.MISSILE_P2_SUSTAIN_START) {
				for (int i = 0; i < MechaAnimTiming.SUSTAIN_CYCLES; i++)
					raw.then(clips[1], LoopType.PLAY_ONCE);
			} else if (clips.length == 2) {
				raw.thenLoop(clips[1]);
			}
			triggerableAnim(anim.name(), raw);
		}
	}

	public void play(MechaBotAnim anim) {
		action = anim;
		setAnimationSpeed(anim.speed());
		forceAnimationReset();
		tryTriggerAnimation(anim.name());
	}

	/**
	 * Releases a held pose on its stop event; a late release for another action is ignored.
	 */
	public void stop(MechaBotAnim anim) {
		if (action != anim) return;
		action = null;
		triggeredAnimation = null;
		currentRawAnimation = null;
		stop();
	}

	public void blend(Collection<? extends CoreGeoBone> bones, double tick) {
		var clip = animationState == State.STOPPED || currentAnimation == null ? null : currentAnimation.animation();
		blender.apply(bones, tick, clip, clip == null ? null : action);
	}

	@Override
	protected double adjustTick(double time) {
		if (shouldResetTick && !justStartedTransition && currentAnimation != null) {
			double duration = currentAnimation.animation().length() / getAnimationSpeed();
			if (animationState == State.TRANSITIONING) {
				tickOffset += duration;
				shouldResetTick = false;
			} else if (animationState == State.RUNNING && time - tickOffset < duration) {
				shouldResetTick = false;
			}
		}
		return super.adjustTick(time);
	}

}
