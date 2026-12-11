package dev.xkmc.gensokyolegacy.mixin.cosmetic;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.gensokyolegacy.content.entity.broom.BroomEntity;
import dev.xkmc.gensokyolegacy.content.item.anchor.AnchorItem;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollDash;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollItem;
import dev.xkmc.gensokyolegacy.content.item.tool.Dowser;
import dev.xkmc.gensokyolegacy.content.item.tool.DowserHalf;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code renderItem} handles held items in both perspectives. The first-person hand uses its own
 * transformations in {@code renderArmWithItem}.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {

	@Shadow
	private void renderArmWithItem(AbstractClientPlayer player, float partialTicks, float pitch,
								   InteractionHand hand, float swingProgress, ItemStack stack,
								   float equippedProgress, PoseStack poseStack,
								   MultiBufferSource buffer, int combinedLight) {
		throw new AssertionError();
	}

	@WrapOperation(method = "renderArmWithItem", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/player/AbstractClientPlayer;isAutoSpinAttack()Z"))
	private boolean gensokyolegacy$scrollDashHands(AbstractClientPlayer player, Operation<Boolean> original) {
		return original.call(player) || DevilScrollDash.isDashing(player);
	}

	@WrapOperation(method = "renderHandsWithItems", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/player/LocalPlayer;getAttackAnim(F)F"))
	private float gensokyolegacy$steadyDashHands(LocalPlayer player, float partialTick, Operation<Float> original) {
		return DevilScrollDash.isDashing(player) ? 0.0F : original.call(player, partialTick);
	}

	@WrapOperation(method = "renderItem", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderStatic("
					+ "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;"
					+ "Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;"
					+ "Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;III)V"))
	private void gensokyolegacy$drawScrollInHand(ItemRenderer renderer, LivingEntity entity, ItemStack stack,
											   ItemDisplayContext context, boolean leftHand, PoseStack poseStack,
											   MultiBufferSource buffer, Level level, int light, int overlay, int seed,
											   Operation<Void> original) {
		boolean held = context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
				|| context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
		if (held && stack.getItem() instanceof DevilScrollItem && DevilScrollItem.isEnabled(stack)
				&& entity instanceof Player player && DevilScrollDash.isDashing(player)) {
			stack = stack.copy();
			DevilScrollItem.setEnabled(stack, false);
		}
		original.call(renderer, entity, stack, context, leftHand, poseStack, buffer, level, light, overlay, seed);
	}

	/**
	 * Nazrin's Dowser in the main hand with an empty offhand draws as its two halves, one per hand.
	 * Purely visual - no slot is touched. The half stacks are dowsers too, so they must not re-split.
	 */
	@Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true, require = 0)
	private void gensokyolegacy$dowserSplitHands(AbstractClientPlayer player, float partialTicks, float pitch,
												 InteractionHand hand, float swingProgress, ItemStack stack,
												 float equippedProgress, PoseStack poseStack,
												 MultiBufferSource buffer, int combinedLight, CallbackInfo ci) {
		if (hand != InteractionHand.MAIN_HAND) return;
		if (!stack.is(GLItems.DOWSER.get())) return;
		if (Dowser.isHalf(stack)) return;
		if (!player.getOffhandItem().isEmpty()) return;
		ci.cancel();
		this.renderArmWithItem(player, partialTicks, pitch, InteractionHand.MAIN_HAND, swingProgress,
				Dowser.ofHalf(DowserHalf.LEFT), equippedProgress, poseStack, buffer, combinedLight);
		this.renderArmWithItem(player, partialTicks, pitch, InteractionHand.OFF_HAND, 0,
				Dowser.ofHalf(DowserHalf.RIGHT), equippedProgress, poseStack, buffer, combinedLight);
	}

	/**
	 * Drops the broom from the rider's hands: the one they sit on is drawn under them by
	 * {@code BroomRenderer}, and the ride ends anyway if no hand keeps a broom ({@code BroomEntity.tick}).
	 */
	@Inject(method = "renderItem", at = @At("HEAD"), cancellable = true, require = 0)
	private void gensokyolegacy$hideRiddenBroom(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
												boolean leftHand, PoseStack poseStack, MultiBufferSource buffer,
												int combinedLight, CallbackInfo ci) {
		if (!stack.is(GLItems.BROOM.get())) return;
		if (!(entity.getVehicle() instanceof BroomEntity)) return;
		ci.cancel();
	}

	/**
	 * The anchor is in the world, not in the hand: while its stack carries the hook's UUID, skip the
	 * held-item draw. The client trusts the UUID alone; the server clears it when the hook is gone.
	 *
	 * @see "doc/design/item/minamitsu_anchor.md §3.3"
	 */
	@Inject(method = "renderItem", at = @At("HEAD"), cancellable = true, require = 0)
	private void gensokyolegacy$hideThrownAnchor(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
												 boolean leftHand, PoseStack poseStack, MultiBufferSource buffer,
												 int combinedLight, CallbackInfo ci) {
		if (!(stack.getItem() instanceof AnchorItem)) return;
		if (!stack.has(GLItems.ANCHOR_LINK)) return;
		ci.cancel();
	}

}
