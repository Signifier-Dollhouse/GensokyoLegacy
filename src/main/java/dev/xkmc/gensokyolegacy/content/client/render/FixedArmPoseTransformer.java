package dev.xkmc.gensokyolegacy.content.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.IArmPoseTransformer;

public record FixedArmPoseTransformer(float armPose) implements IArmPoseTransformer {

	public static FixedArmPoseTransformer ofDeg(float deg) {
		return new FixedArmPoseTransformer(Mth.DEG_TO_RAD * deg);
	}

	@Override
	public void applyTransform(
			HumanoidModel<?> model,
			LivingEntity entity,
			HumanoidArm arm
	) {
		if (arm == HumanoidArm.RIGHT) {
			model.rightArm.xRot = -armPose;
		} else {
			model.leftArm.xRot = -armPose;
		}
	}
}