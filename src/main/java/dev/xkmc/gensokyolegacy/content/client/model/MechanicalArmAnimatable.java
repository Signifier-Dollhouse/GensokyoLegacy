package dev.xkmc.gensokyolegacy.content.client.model;

import com.mojang.blaze3d.Blaze3D;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Runs the supplied arm clips against one mechanical arm: {@code stickout} while a target is in
 * range and {@code takeback} otherwise. Each arm gets its own manager via the layer's instance id.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class MechanicalArmAnimatable implements GeoAnimatable {

	private static final RawAnimation STICKOUT = RawAnimation.begin().thenPlayAndHold("stickout");
	private static final RawAnimation TAKEBACK = RawAnimation.begin().thenPlayAndHold("takeback");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this, false);

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "arm", 0, this::arm));
	}

	private PlayState arm(AnimationState<MechanicalArmAnimatable> state) {
		return state.setAndContinue(state.isMoving() ? STICKOUT : TAKEBACK);
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	/**
	 * The geckolib clock, as there is no entity to tick this animatable.
	 */
	@Override
	public double getTick(Object object) {
		return Blaze3D.getTime() * 20;
	}

}
