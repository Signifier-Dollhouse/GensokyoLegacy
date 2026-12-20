package dev.xkmc.gensokyolegacy.content.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;

/**
 * {@link HumanoidModel.ArmPose} extensions, referenced by {@code META-INF/enumextensions.json}.
 *
 * @see "doc/design/item/border_umbrella.md"
 */
public final class GLArmPoses {

	public static final EnumProxy<HumanoidModel.ArmPose> HOLD_UMBRELLA = new EnumProxy<>(
			HumanoidModel.ArmPose.class, false, FixedArmPoseTransformer.ofDeg(50));

	/**
	 * Both arms in the bow-drawing pose while a water pistol is held. Two-handed so the player renderer keeps it
	 * as the main hand's pose and the transformer writes the other arm; the pose itself handles either hand.
	 */
	public static final EnumProxy<HumanoidModel.ArmPose> BOW_ARMS = new EnumProxy<>(
			HumanoidModel.ArmPose.class, true, new BowArmsTransformer());

	private GLArmPoses() {
	}

}
