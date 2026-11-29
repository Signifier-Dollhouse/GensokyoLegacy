package dev.xkmc.gensokyolegacy.content.entity.dolls.impl;

import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

/**
 * Arms a single lance flash 100 ms after the attack triggers, consumed by the held-item render.
 * Keeps the lance axis fixed after the entry transition while the attack moves the hand.
 * <p>
 * The attack clip differs per rig, so it is passed in rather than read from {@link DollGeo}.
 */
public class DollOneShotController<T extends GeoEntity> extends AnimationController<T> {

	private static final long SPEAR_DELAY_MILLIS = 100;

	private final RawAnimation attackAnimation;
	private boolean spearParticleReady;
	private long spearParticleTime;
	@Nullable
	private Vector3f spearDirection;

	public DollOneShotController(T animatable, RawAnimation attackAnimation,
								 AnimationStateHandler<T> handler) {
		super(animatable, DollRig.ONE_SHOT_CONTROLLER, DollRig.ANIM_TRANSITION, handler);
		this.attackAnimation = attackAnimation;
	}

	@Override
	public boolean tryTriggerAnimation(String animName) {
		if (!super.tryTriggerAnimation(animName)) return false;
		spearDirection = null;
		spearParticleReady = attackAnimation.equals(triggeredAnimation);
		spearParticleTime = Util.getMillis() + SPEAR_DELAY_MILLIS;
		return true;
	}

	@Nullable
	public Matrix4f stabilizeSpearPose(Matrix4f pose, Vector3f direction) {
		if (getAnimationState() != State.RUNNING || !attackAnimation.equals(triggeredAnimation)) {
			spearDirection = null;
			return null;
		}
		if (direction.lengthSquared() < 1e-6F) return null;
		if (spearDirection == null) {
			spearDirection = new Vector3f(direction).normalize();
			return null;
		}
		var rotation = new Quaternionf().rotationTo(direction, spearDirection);
		Matrix4f corrected = new Matrix4f(pose).rotateLocal(rotation)
				.setTranslation(pose.m30(), pose.m31(), pose.m32());
		return new Matrix4f(pose).invert().mul(corrected);
	}

	public boolean consumeSpearParticle() {
		if (!spearParticleReady || Util.getMillis() < spearParticleTime) return false;
		spearParticleReady = false;
		return true;
	}

}
