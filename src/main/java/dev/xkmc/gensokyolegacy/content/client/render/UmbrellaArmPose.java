package dev.xkmc.gensokyolegacy.content.client.render;

import dev.xkmc.gensokyolegacy.content.item.umbrella.BorderUmbrellaItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

public final class UmbrellaArmPose implements IClientItemExtensions {

	public static final UmbrellaArmPose INSTANCE = new UmbrellaArmPose();

	private UmbrellaArmPose() {
	}

	@Override
	public @Nullable HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
		return BorderUmbrellaItem.isOpen(stack) ? GLArmPoses.HOLD_UMBRELLA.getValue() : null;
	}

}
