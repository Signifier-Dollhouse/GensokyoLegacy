package dev.xkmc.gensokyolegacy.content.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

/**
 * The water pistol holds its arms in the bow-drawing pose, whichever hand carries it: {@link GLArmPoses#BOW_ARMS}
 * writes both arms, so a single pistol alone already reads as a two-handed grip.
 */
public final class WaterPistolArmPose implements IClientItemExtensions {

	public static final WaterPistolArmPose INSTANCE = new WaterPistolArmPose();

	private WaterPistolArmPose() {
	}

	@Override
	public @Nullable HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
		return GLArmPoses.BOW_ARMS.getValue();
	}

}
