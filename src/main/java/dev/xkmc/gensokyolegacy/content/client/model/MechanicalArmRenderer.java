package dev.xkmc.gensokyolegacy.content.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackMechanicalArm;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackUpgrades;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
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
 * Shared by the third-person layer and the first-person hand pass.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class MechanicalArmRenderer implements GeoRenderer<MechanicalArmAnimatable> {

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

	public void renderThirdPerson(PoseStack pose, MultiBufferSource buffer, int light, LivingEntity wearer,
								  ItemStack backpack, int overlay, float limbSwing, float limbSwingAmount,
								  float partialTick, ModelPart body) {
		int installed = BackpackMechanicalArm.installedMask(backpack);
		if (installed == 0) return;
		BakedGeoModel baked = model.getBakedModel(model.getModelResource(animatable));
		pose.pushPose();
		body.translateAndRotate(pose);
		for (int i = 0; i < BackpackUpgrades.SIZE; i++) {
			if ((installed & (1 << i)) == 0) continue;
			int ordinal = Integer.bitCount(installed & ((1 << i) - 1));
			int side = (ordinal & 1) == 0 ? -1 : 1;
			float y = ordinal < 2 ? 0.23F : 0.53F;
			Vector3f dir = thirdPersonDirection(wearer, backpack, i, partialTick, body);
			renderArm(pose, buffer, light, wearer, backpack, overlay, i, side, side * 0.49F, y,
					0.50F, limbSwing, limbSwingAmount, partialTick, baked, dir, false);
		}
		animatable.setHeldItem(ItemStack.EMPTY);
		pose.popPose();
	}

	public void renderFirstPerson(PoseStack pose, MultiBufferSource buffer, int light, LivingEntity wearer,
								  ItemStack backpack, int overlay, float partialTick, Camera camera) {
		int installed = BackpackMechanicalArm.installedMask(backpack);
		if (installed == 0) return;
		BakedGeoModel baked = model.getBakedModel(model.getModelResource(animatable));
		pose.pushPose();
		for (int i = 0; i < BackpackUpgrades.SIZE; i++) {
			if ((installed & (1 << i)) == 0) continue;
			int ordinal = Integer.bitCount(installed & ((1 << i) - 1));
			int side = (ordinal & 1) == 0 ? -1 : 1;
			float y = ordinal < 2 ? -0.35F : -0.65F;
			float x = side * 0.49F;
			float z = 0.50F;
			Vector3f dir = firstPersonDirection(wearer, backpack, i, partialTick, camera, x, y, z);
			renderArm(pose, buffer, light, wearer, backpack, overlay, i, side, x, y, z, 0F, 0F,
					partialTick, baked, dir, true);
		}
		animatable.setHeldItem(ItemStack.EMPTY);
		pose.popPose();
	}

	private void renderArm(PoseStack pose, MultiBufferSource buffer, int light, LivingEntity wearer,
						   ItemStack backpack, int overlay, int i, int side, float x, float y, float z,
						   float limbSwing, float limbSwingAmount, float partialTick,
						   BakedGeoModel baked, @Nullable Vector3f dir, boolean firstPerson) {
		int holding = BackpackMechanicalArm.holdingMask(backpack);
		int active = BackpackMechanicalArm.activeMask(backpack);
		boolean activeArm = (active & (1 << i)) != 0;
		// keyed by wearer and slot index so each arm keeps its own animation timeline
		long key = (long) wearer.getUUID().hashCode() * 31 + i;
		AnimationState<MechanicalArmAnimatable> state = new AnimationState<>(animatable, limbSwing,
				limbSwingAmount, partialTick, activeArm);
		model.handleAnimations(animatable, key, state, partialTick);
		ResourceLocation texture = GensokyoLegacy.loc((holding & (1 << i)) != 0
				? "textures/geo/mechanical_arm_hold.png" : "textures/geo/mechanical_arm_empty.png");
		animatable.setHeldItem(GLBackpacks.getArmItem(backpack, i));
		animatable.setFirstPerson(firstPerson);
		RenderType renderType = getRenderType(animatable, texture, buffer, partialTick);
		pose.pushPose();
		pose.translate(x, y, z);
		aim(pose, dir, side * 90F, key, activeArm || animatable.isAnimating(key));
		pose.scale(1, -1, -1);
		this.actuallyRender(pose, animatable, baked, renderType, buffer, buffer.getBuffer(renderType),
				false, partialTick, light, overlay, 0xFFFFFFFF);
		pose.popPose();
	}

	/**
	 * Rotates the arm mount so its local extension (+Z after the model's y/z flip) points at the
	 * target in the wearer's body frame; idle arms drift back to the side mount yaw. The mount
	 * rotation is held while the arm clip is advancing and lerped toward the desired aim otherwise.
	 */
	private void aim(PoseStack pose, @Nullable Vector3f dir, float fallbackYaw, long key, boolean locked) {
		float desiredYaw = fallbackYaw;
		float desiredPitch = 0F;
		if (dir != null && dir.lengthSquared() > 1.0E-6F) {
			dir.normalize();
			desiredYaw = (float) Math.toDegrees(Math.atan2(dir.x, dir.z));
			desiredPitch = (float) Math.toDegrees(-Math.asin(Mth.clamp(dir.y, -1F, 1F)));
		}
		ArmAim aim = aims.computeIfAbsent(key, k -> new ArmAim(fallbackYaw));
		if (!locked) {
			float delta = Minecraft.getInstance().getTimer().getRealtimeDeltaTicks();
			float factor = 1F - (float) Math.exp(-delta * AIM_LERP_RATE);
			aim.yaw = Mth.wrapDegrees(Mth.rotLerp(factor, aim.yaw, desiredYaw));
			aim.pitch = Mth.lerp(factor, aim.pitch, desiredPitch);
		}
		pose.mulPose(Axis.YP.rotationDegrees(aim.yaw));
		pose.mulPose(Axis.XP.rotationDegrees(aim.pitch));
	}

	@Nullable
	private static Vector3f thirdPersonDirection(LivingEntity wearer, ItemStack backpack, int i,
												 float partialTick, ModelPart body) {
		Entity target = target(wearer, backpack, i);
		if (target == null) return null;
		Vec3 from = wearer.getPosition(partialTick).add(0, wearer.getBbHeight() * 0.5, 0);
		Vec3 to = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.5, 0);
		Vector3f dir = new Vector3f((float) (to.x - from.x), (float) (to.y - from.y),
				(float) (to.z - from.z));
		if (dir.lengthSquared() <= 1.0E-6F) return null;
		dir.normalize();
		float bodyYaw = Mth.rotLerp(partialTick, wearer.yBodyRotO, wearer.yBodyRot);
		dir.rotateY((float) Math.toRadians(bodyYaw - 180F));
		dir.x = -dir.x;
		dir.y = -dir.y;
		if (body.xRot != 0F || body.yRot != 0F || body.zRot != 0F) {
			Quaternionf inv = new Quaternionf()
					.rotationZYX(body.zRot, body.yRot, body.xRot).conjugate();
			dir.rotate(inv);
		}
		return dir;
	}

	@Nullable
	private static Vector3f firstPersonDirection(LivingEntity wearer, ItemStack backpack, int i,
												 float partialTick, Camera camera, float mountX, float mountY,
												 float mountZ) {
		Entity target = target(wearer, backpack, i);
		if (target == null) return null;
		Vec3 to = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.5, 0);
		Vec3 delta = to.subtract(camera.getPosition());
		Vector3f dir = new Vector3f((float) delta.x, (float) delta.y, (float) delta.z);
		if (dir.lengthSquared() <= 1.0E-6F) return null;
		dir.rotate(new Quaternionf(camera.rotation()).conjugate());
		dir.sub(mountX, mountY, mountZ);
		if (dir.lengthSquared() <= 1.0E-6F) return null;
		dir.normalize();
		return dir;
	}

	@Nullable
	private static Entity target(LivingEntity wearer, ItemStack backpack, int i) {
		int targetId = GLBackpacks.getArmTarget(backpack, i);
		return targetId < 0 || wearer.level() == null ? null : wearer.level().getEntity(targetId);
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
