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
	 * Initialises this class during client setup, before HumanoidModel caches its pose switch map.
	 * See "doc/design/item/border_umbrella.md" §4.
	 */
	public static void init() {
	}

	private GLArmPoses() {
	}

}
