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

	private GLArmPoses() {
	}

}
