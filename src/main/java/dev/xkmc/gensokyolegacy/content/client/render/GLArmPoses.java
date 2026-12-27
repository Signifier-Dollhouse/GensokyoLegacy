package dev.xkmc.gensokyolegacy.content.client.render;

import net.minecraft.client.model.HumanoidModel;

/**
 * {@link HumanoidModel.ArmPose} extensions, created through Forge's enum extension.
 *
 * @see "doc/design/item/border_umbrella.md"
 */
public final class GLArmPoses {

	public static final HumanoidModel.ArmPose HOLD_UMBRELLA = HumanoidModel.ArmPose.create(
			"GENSOKYOLEGACY_HOLD_UMBRELLA", false, FixedArmPoseTransformer.ofDeg(50));

	/**
	 * Both arms in the bow-drawing pose while a water pistol is held. Two-handed so the player renderer keeps it
	 * as the main hand's pose and the transformer writes the other arm; the pose itself handles either hand.
	 */
	public static final HumanoidModel.ArmPose BOW_ARMS = HumanoidModel.ArmPose.create(
			"GENSOKYOLEGACY_BOW_ARMS", true, new BowArmsTransformer());

	private GLArmPoses() {
	}

	public static void register(){

	}

}
