package dev.xkmc.gensokyolegacy.content.client.model;

import com.mojang.blaze3d.Blaze3D;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Runs the supplied arm clips against one mechanical arm: {@code stickout} during an active pulse
 * and {@code takeback} otherwise. Each arm gets its own manager via the renderer's instance key.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class MechanicalArmAnimatable implements GeoAnimatable {

	private static final RawAnimation STICKOUT = RawAnimation.begin().thenPlayAndHold("stickout");
	private static final RawAnimation TAKEBACK = RawAnimation.begin().thenPlayAndHold("takeback");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this, true);
	private ItemStack heldItem = ItemStack.EMPTY;
	private boolean firstPerson;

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

	public ItemStack getHeldItem() {
		return heldItem;
	}

	public void setHeldItem(ItemStack heldItem) {
		this.heldItem = heldItem;
	}

	public boolean isFirstPerson() {
		return firstPerson;
	}

	public void setFirstPerson(boolean firstPerson) {
		this.firstPerson = firstPerson;
	}

	/**
	 * Whether this arm's clip is still advancing, so its mount rotation can stay locked while the
	 * arm is moving.
	 */
	public boolean isAnimating(long key) {
		AnimationController<?> controller =
				cache.getManagerForId(key).getAnimationControllers().get("arm");
		if (controller == null) return false;
		// hold_on_last_frame pauses the controller, which is the resting pose, not an active clip
		AnimationController.State state = controller.getAnimationState();
		return state == AnimationController.State.RUNNING || state == AnimationController.State.TRANSITIONING;
	}

	/**
	 * The geckolib clock, as there is no entity to tick this animatable.
	 */
	@Override
	public double getTick(Object object) {
		return Blaze3D.getTime() * 20;
	}

}
