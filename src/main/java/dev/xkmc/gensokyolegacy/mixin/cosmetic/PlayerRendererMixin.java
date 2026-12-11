package dev.xkmc.gensokyolegacy.mixin.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollDash;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin
		extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

	protected PlayerRendererMixin(EntityRendererProvider.Context context, PlayerModel<AbstractClientPlayer> model,
								  float shadowRadius) {
		super(context, model, shadowRadius);
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;"
			+ "Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("HEAD"), cancellable = true,
			require = 0)
	private void gensokyolegacy$scrollDashLean(AbstractClientPlayer player, PoseStack poseStack, float ageInTicks,
											  float bodyYaw, float partialTick, float scale, CallbackInfo ci) {
		if (!DevilScrollDash.isDashing(player) || player.isAutoSpinAttack() || player.isSleeping()) return;
		super.setupRotations(player, poseStack, ageInTicks, bodyYaw, partialTick, scale);
		poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F - player.getXRot()));
		ci.cancel();
	}

}
