package dev.xkmc.gensokyolegacy.mixin.cosmetic;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollDash;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

	@Unique
	private static final float HELD_ITEM_PITCH = -(float) (Math.PI / 10.0);

	@WrapOperation(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", require = 0,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/HumanoidModel;"
					+ "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"))
	private void gensokyolegacy$steadyDashLimbs(PlayerModel<?> model, LivingEntity entity,
											   float limbSwing, float limbSwingAmount, float ageInTicks,
											   float headYaw, float headPitch, Operation<Void> original) {
		if (entity instanceof Player player && DevilScrollDash.isDashing(player)) {
			model.attackTime = 0;
			model.swimAmount = 0;
			model.crouching = false;
			model.riding = false;

			var mainArmPose = gensokyolegacy$grip(player.getMainHandItem());
			var offArmPose = gensokyolegacy$grip(player.getOffhandItem());
			boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
			model.rightArmPose = rightHanded ? mainArmPose : offArmPose;
			model.leftArmPose = rightHanded ? offArmPose : mainArmPose;
			original.call(model, entity, 0.0F, 0.0F, 0.0F, headYaw, headPitch);
			model.rightArm.xRot = model.rightArmPose == HumanoidModel.ArmPose.ITEM ? HELD_ITEM_PITCH : 0.0F;
			model.leftArm.xRot = model.leftArmPose == HumanoidModel.ArmPose.ITEM ? HELD_ITEM_PITCH : 0.0F;
			return;
		}
		original.call(model, entity, limbSwing, limbSwingAmount, ageInTicks, headYaw, headPitch);
	}

	@Unique
	private static HumanoidModel.ArmPose gensokyolegacy$grip(ItemStack stack) {
		return stack.isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
	}

}
