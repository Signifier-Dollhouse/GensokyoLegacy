package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.keyframe.BoneAnimation;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

final class MechaPoseBlender {

	private static final int RELEASE_TICKS = 3;

	private final Map<String, Pose> poses = new HashMap<>();
	private @Nullable Animation previousClip;
	private @Nullable MechaBotAnim previousAction;
	private double lastTick;

	void apply(Collection<? extends CoreGeoBone> bones, double tick, @Nullable Animation clip, @Nullable MechaBotAnim action) {
		if (tick < lastTick || tick - lastTick > 5) poses.clear();
		boolean changed = poses.isEmpty() || clip != previousClip || action != previousAction;
		int blend = changed && action != null
				? action.blendFrom(previousAction, previousClip == null ? null : previousClip.name()) : 0;
		for (var bone : bones) {
			String name = bone.getName();
			if (name.equals("Effect") || name.startsWith("Light_")
					|| name.contains("Fire") || name.contains("ChestGun")) continue;
			var pose = poses.computeIfAbsent(name, key -> new Pose());
			if (changed) pose.transition(track(clip, name), tick, blend);
			pose.apply(bone, tick);
		}
		previousClip = clip;
		previousAction = action;
		lastTick = tick;
	}

	private static @Nullable BoneAnimation track(@Nullable Animation clip, String name) {
		if (clip != null) {
			for (var track : clip.boneAnimations()) if (track.boneName().equals(name)) return track;
		}
		return null;
	}

	private static final class Pose {
		private final Channel rotation = new Channel();
		private final Channel position = new Channel();
		private final Channel scale = new Channel();

		void transition(@Nullable BoneAnimation track, double tick, int blend) {
			rotation.transition(track != null && !track.rotationKeyFrames().xKeyframes().isEmpty(), tick, blend);
			position.transition(track != null && !track.positionKeyFrames().xKeyframes().isEmpty(), tick, blend);
			scale.transition(track != null && !track.scaleKeyFrames().xKeyframes().isEmpty(), tick, blend);
		}

		void apply(CoreGeoBone bone, double tick) {
			if (rotation.sample(tick, bone.getRotX(), bone.getRotY(), bone.getRotZ()))
				bone.updateRotation(rotation.pose.x, rotation.pose.y, rotation.pose.z);
			if (position.sample(tick, bone.getPosX(), bone.getPosY(), bone.getPosZ()))
				bone.updatePosition(position.pose.x, position.pose.y, position.pose.z);
			if (scale.sample(tick, bone.getScaleX(), bone.getScaleY(), bone.getScaleZ()))
				bone.updateScale(scale.pose.x, scale.pose.y, scale.pose.z);
			bone.resetStateChanges();
		}
	}

	private static final class Channel {
		private final Vector3f pose = new Vector3f();
		private final Vector3f from = new Vector3f();
		private boolean initialized, controlled;
		private double start;
		private int duration;

		void transition(boolean next, double tick, int blend) {
			if (!controlled && !next) return;
			from.set(pose);
			start = tick;
			duration = !initialized ? 0 : next ? blend : RELEASE_TICKS;
			controlled = next;
		}

		boolean sample(double tick, float x, float y, float z) {
			initialized = true;
			pose.set(x, y, z);
			if (duration == 0 || tick - start >= duration) return false;
			float t = (float) ((tick - start) / duration);
			from.lerp(pose, t * t * (3 - 2 * t), pose);
			return true;
		}
	}

}
