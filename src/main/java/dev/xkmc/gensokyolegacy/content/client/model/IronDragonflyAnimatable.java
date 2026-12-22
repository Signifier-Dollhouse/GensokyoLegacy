package dev.xkmc.gensokyolegacy.content.client.model;

import com.mojang.blaze3d.Blaze3D;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Runs the supplied {@code spin} clip against the dragonfly only while its wearer is flying. There is no
 * entity to tick it, so the layer hands a state built from the wearer each frame, keyed per wearer.
 */
public class IronDragonflyAnimatable implements GeoAnimatable {

	private static final RawAnimation SPIN = RawAnimation.begin().thenLoop("spin");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this, false);

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "rotor", 0, this::rotor));
	}

	private PlayState rotor(AnimationState<IronDragonflyAnimatable> state) {
		return state.isMoving() ? state.setAndContinue(SPIN) : PlayState.STOP;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public double getTick(Object object) {
		return Blaze3D.getTime() * 20;
	}

}
