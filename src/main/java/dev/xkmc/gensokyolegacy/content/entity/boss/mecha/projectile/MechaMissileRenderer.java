package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The rig's nose is modelled along -Z. GeckoLib only applies {@code 180 - yaw} to living entities,
 * so a projectile has to be aimed here from its own (smoothed, synced) flight rotation.
 */
public class MechaMissileRenderer extends GeoEntityRenderer<MechaMissile> {

	public MechaMissileRenderer(EntityRendererProvider.Context context) {
		super(context, new MechaMissileModel());
	}

	@Override
	protected void applyRotations(MechaMissile animatable, PoseStack poseStack, float ageInTicks,
								  float rotationYaw, float partialTick, float nativeScale) {
		float yaw = Mth.rotLerp(partialTick, animatable.yRotO, animatable.getYRot()) + 180f;
		float pitch = Mth.lerp(partialTick, animatable.xRotO, animatable.getXRot());
		poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
		poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
	}

}
