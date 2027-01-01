package dev.xkmc.gensokyolegacy.content.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.gensokyolegacy.compat.curios.CuriosManager;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackMechanicalArm;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackUpgrades;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws up to four mechanical arms around a worn backpack from the packed arm-state component,
 * one geckolib manager per arm and texture chosen by whether its reference slot holds an item.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class MechanicalArmLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M>
		implements GeoRenderer<MechanicalArmAnimatable> {

	private static final float AIM_LERP_RATE = 0.35F;

	private final MechanicalArmModel model = new MechanicalArmModel();
	private final MechanicalArmAnimatable animatable = new MechanicalArmAnimatable();
	private final List<GeoRenderLayer<MechanicalArmAnimatable>> layers =
			List.of(new MechanicalArmHeldItemLayer(this));
	private final Map<Long, ArmAim> aims = new HashMap<>();

	private static final class ArmAim {
		private float yaw;
		private float pitch;

		private ArmAim(float yaw) {
			this.yaw = yaw;
		}
	}

	public MechanicalArmLayer(RenderLayerParent<T, M> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffer, int light, T entity, float limbSwing,
					   float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
					   float headPitch) {
		ItemStack backpack = CuriosManager.getBackpack(entity, true).orElse(null);
		if (backpack == null) return;
		int installed = BackpackMechanicalArm.installedMask(backpack);
		if (installed == 0) return;
		if (entity.isInvisible() && !Minecraft.getInstance().shouldEntityAppearGlowing(entity)) return;
		int holding = BackpackMechanicalArm.holdingMask(backpack);
		int active = BackpackMechanicalArm.activeMask(backpack);
		BakedGeoModel baked = model.getBakedModel(model.getModelResource(animatable));
		pose.pushPose();
		getParentModel().body.translateAndRotate(pose);
		for (int i = 0; i < BackpackUpgrades.SIZE; i++) {
			if ((installed & (1 << i)) == 0) continue;
			int ordinal = Integer.bitCount(installed & ((1 << i) - 1));
			int side = (ordinal & 1) == 0 ? -1 : 1;
			float y = ordinal < 2 ? 0.23F : 0.53F;
			boolean activeArm = (active & (1 << i)) != 0;
			// keyed by wearer and slot index so each arm keeps its own animation timeline
			long key = (long) entity.getUUID().hashCode() * 31 + i;
			AnimationState<MechanicalArmAnimatable> state = new AnimationState<>(animatable, limbSwing,
					limbSwingAmount, partialTick, activeArm);
			model.handleAnimations(animatable, key, state, partialTick);
			ResourceLocation texture = GensokyoLegacy.loc((holding & (1 << i)) != 0
					? "textures/geo/mechanical_arm_hold.png" : "textures/geo/mechanical_arm_empty.png");
			animatable.setHeldItem(GLBackpacks.getArmItem(backpack, i));
			RenderType renderType = getRenderType(animatable, texture, buffer, partialTick);
			pose.pushPose();
			pose.translate(side * 0.49F, y, 0.50F);
			aim(pose, entity, GLBackpacks.getArmTarget(backpack, i), side, partialTick, key,
					activeArm || animatable.isAnimating(key));
			pose.scale(1, -1, -1);
			this.actuallyRender(pose, animatable, baked, renderType, buffer, buffer.getBuffer(renderType),
					false, partialTick, light, LivingEntityRenderer.getOverlayCoords(entity, 0), 0xFFFFFFFF);
			pose.popPose();
		}
		animatable.setHeldItem(ItemStack.EMPTY);
		pose.popPose();
	}

	/**
	 * Rotates the arm mount so its local extension (+Z after the model's y/z flip) points at the
	 * target in the wearer's body frame; idle arms drift back to the side mount yaw. The mount
	 * rotation is held while the arm clip is advancing and lerped toward the desired aim otherwise.
	 */
	private void aim(PoseStack pose, T entity, int targetId, int side, float partialTick, long key,
					 boolean locked) {
		float desiredYaw = side * 90F;
		float desiredPitch = 0F;
		Entity target = targetId < 0 ? null : entity.level().getEntity(targetId);
		if (target != null) {
			Vec3 from = entity.getPosition(partialTick).add(0, entity.getBbHeight() * 0.5, 0);
			Vec3 to = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.5, 0);
			Vector3f dir = new Vector3f((float) (to.x - from.x), (float) (to.y - from.y),
					(float) (to.z - from.z));
			if (dir.lengthSquared() > 1.0E-6F) {
				dir.normalize();
				float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
				dir.rotateY((float) Math.toRadians(bodyYaw - 180F));
				dir.x = -dir.x;
				dir.y = -dir.y;
				ModelPart body = getParentModel().body;
				if (body.xRot != 0F || body.yRot != 0F || body.zRot != 0F) {
					Quaternionf inv = new Quaternionf()
							.rotationZYX(body.zRot, body.yRot, body.xRot).conjugate();
					dir.rotate(inv);
				}
				desiredYaw = (float) Math.toDegrees(Math.atan2(dir.x, dir.z));
				desiredPitch = (float) Math.toDegrees(-Math.asin(Mth.clamp(dir.y, -1F, 1F)));
			}
		}
		ArmAim aim = aims.computeIfAbsent(key, k -> new ArmAim(side * 90F));
		if (!locked) {
			float delta = Minecraft.getInstance().getTimer().getRealtimeDeltaTicks();
			float factor = 1F - (float) Math.exp(-delta * AIM_LERP_RATE);
			aim.yaw = Mth.wrapDegrees(Mth.rotLerp(factor, aim.yaw, desiredYaw));
			aim.pitch = Mth.lerp(factor, aim.pitch, desiredPitch);
		}
		pose.mulPose(Axis.YP.rotationDegrees(aim.yaw));
		pose.mulPose(Axis.XP.rotationDegrees(aim.pitch));
	}

	@Override
	public MechanicalArmModel getGeoModel() {
		return model;
	}

	@Override
	public MechanicalArmAnimatable getAnimatable() {
		return animatable;
	}

	@Override
	public List<GeoRenderLayer<MechanicalArmAnimatable>> getRenderLayers() {
		return layers;
	}

	@Override
	public void fireCompileRenderLayersEvent() {
	}

	@Override
	public boolean firePreRenderEvent(PoseStack poseStack, BakedGeoModel bakedModel,
									  MultiBufferSource bufferSource, float partialTick, int packedLight) {
		return false;
	}

	@Override
	public void firePostRenderEvent(PoseStack poseStack, BakedGeoModel bakedModel,
									MultiBufferSource bufferSource, float partialTick, int packedLight) {
	}

	@Override
	public void updateAnimatedTextureFrame(MechanicalArmAnimatable animatable) {
	}

}
