package dev.xkmc.gensokyolegacy.content.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.IArmPoseTransformer;

/**
 * Both arms up as if drawing a bow: the same angles vanilla's {@code BOW_AND_ARROW} pose writes, but applied
 * to both sides, so a two-handed held item reads the same from either arm.
 */
public record BowArmsTransformer() implements IArmPoseTransformer {

	@Override
	public void applyTransform(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
		model.rightArm.yRot = -0.1F + model.head.yRot;
		model.leftArm.yRot = 0.1F + model.head.yRot + 0.4F;
		model.rightArm.xRot = (float) (-Math.PI / 2) + model.head.xRot;
		model.leftArm.xRot = (float) (-Math.PI / 2) + model.head.xRot;
	}

}
