package dev.xkmc.gensokyolegacy.content.entity.dolls.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.gensokyolegacy.content.entity.dolls.impl.DollOneShotController;
import dev.xkmc.gensokyolegacy.content.entity.dolls.impl.DollRig;
import dev.xkmc.gensokyolegacy.init.registrate.GLParticles;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The lance flash every doll rig shares: stabilizes the weapon axis while {@code attack} runs, then
 * emits one {@link GLParticles#SPEAR} at the weapon tip once the controller's delay has passed.
 *
 * @see "doc/design/doll/loadout.md"
 */
public abstract class SpearFlashRenderer<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T> {

	protected SpearFlashRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
		super(context, model);
	}

	/**
	 * Applies the lance pose correction and, once armed, emits the impact flash.
	 */
	void renderLance(T entity, PoseStack poseStack, ItemStack stack,
					 ItemDisplayContext context, float partialTick) {
		SpearPose spear = spearPose(entity, poseStack, stack, context, partialTick);
		stabilizeSpearPose(entity, poseStack, spear.direction());
		if (!consumeSpearParticle(entity)) return;
		spear = spearPose(entity, poseStack, stack, context, partialTick);
		Vec3 tip = spear.tip();
		Vec3 direction = spear.direction();
		entity.level().addParticle(GLParticles.SPEAR.get(), tip.x, tip.y, tip.z,
				direction.x, direction.y, direction.z);
	}

	private SpearPose spearPose(T entity, PoseStack poseStack, ItemStack stack,
								ItemDisplayContext context, float partialTick) {
		poseStack.pushPose();
		var itemRenderer = Minecraft.getInstance().getItemRenderer();
		var model = itemRenderer.getModel(stack, entity.level(), entity, entity.getId());
		ForgeHooksClient.handleCameraTransforms(poseStack, model, context, false);
		poseStack.translate(-0.5F, -0.5F, -0.5F);
		Vec3 tip = itemPointToWorld(entity, poseStack, new Vector3f(8F / 16, 2.5F / 16, -11F / 16),
				partialTick);
		Vec3 shaft = itemPointToWorld(entity, poseStack, new Vector3f(8F / 16, 2.5F / 16, 17F / 16),
				partialTick);
		poseStack.popPose();
		return new SpearPose(tip, tip.subtract(shaft).normalize());
	}

	private boolean consumeSpearParticle(T entity) {
		var controller = oneShotController(entity);
		return controller != null && controller.consumeSpearParticle();
	}

	private void stabilizeSpearPose(T entity, PoseStack poseStack, Vec3 direction) {
		var controller = oneShotController(entity);
		if (controller == null) return;
		Matrix4f pose = new Matrix4f(entityRenderTranslations).invert().mul(poseStack.last().pose());
		var correction = controller.stabilizeSpearPose(pose, direction.toVector3f());
		if (correction != null) poseStack.mulPoseMatrix(correction);
	}

	private Vec3 itemPointToWorld(T entity, PoseStack poseStack, Vector3f point, float partialTick) {
		Vector3f offset = new Matrix4f(entityRenderTranslations).invert().mul(poseStack.last().pose())
				.transformPosition(point);
		return entity.getPosition(partialTick).add(offset.x, offset.y, offset.z);
	}

	@Nullable
	private DollOneShotController<T> oneShotController(T entity) {
		var controller = entity.getAnimatableInstanceCache()
				.<T>getManagerForId(getInstanceId(entity))
				.getAnimationControllers().get(DollRig.ONE_SHOT_CONTROLLER);
		if (!(controller instanceof DollOneShotController<?>)) return null;
		@SuppressWarnings("unchecked")
		var typed = (DollOneShotController<T>) controller;
		return typed;
	}

	private record SpearPose(Vec3 tip, Vec3 direction) {
	}

}
