package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtils;

import java.util.Map;
import java.util.WeakHashMap;

public class MechaBotRenderer extends GeoEntityRenderer<MechaBotEntity> {

	private final Map<MechaBotEntity, int[]> lastExhaustTick = new WeakHashMap<>();

	public MechaBotRenderer(EntityRendererProvider.Context context) {
		super(context, new MechaBotModel());
	}

	@Override
	public void renderRecursively(PoseStack poseStack, MechaBotEntity bot, GeoBone bone, RenderType renderType,
								  MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
								  float partialTick, int packedLight, int packedOverlay,
								  float red, float green, float blue, float alpha) {
		if (!isReRender) {
			switch (bone.getName()) {
				case "ChestAmor_Fire" -> emitExhaust(poseStack, bot, bone, partialTick, 0);
				case "LeftFootArmor_Fire" -> emitExhaust(poseStack, bot, bone, partialTick, 1);
				case "RightFootArmor_Fire" -> emitExhaust(poseStack, bot, bone, partialTick, 2);
			}
		}
		super.renderRecursively(poseStack, bot, bone, renderType, buffers, buffer, isReRender, partialTick,
				packedLight, packedOverlay, red, green, blue, alpha);
	}

	private void emitExhaust(PoseStack stack, MechaBotEntity bot, GeoBone fire, float partialTick, int nozzle) {
		if (fire.getScaleY() <= 0 || fire.isHidden() || fire.isHidingChildren()) return;
		if (bot.isInvisible() || Minecraft.getInstance().level == null) return;
		var housing = fire.getParent();
		if (housing == null || housing.getCubes().isEmpty()) return;
		int[] last = lastExhaustTick.computeIfAbsent(bot, key -> new int[]{-1, -1, -1});
		if (last[nozzle] == bot.tickCount) return;
		last[nozzle] = bot.tickCount;

		var cube = housing.getCubes().get(0);
		for (var face : cube.quads()) {
			if (face == null || face.direction() != Direction.DOWN) continue;
			stack.pushPose();
			RenderUtils.translateToPivotPoint(stack, cube);
			RenderUtils.rotateMatrixAroundCube(stack, cube);
			RenderUtils.translateAwayFromPivotPoint(stack, cube);
			var matrix = RenderUtils.invertAndMultiplyMatrices(stack.last().pose(), entityRenderTranslations);
			stack.popPose();

			var vertices = face.vertices();
			var center = new Vector3f(vertices[0].position()).lerp(vertices[2].position(), 0.5f);
			var offset = matrix.transformPosition(center);
			var axis = new Vec3(matrix.transformDirection(new Vector3f(face.normal()))).normalize();
			var pos = new Vec3(bot.xOld, bot.yOld, bot.zOld).lerp(bot.position(), partialTick)
					.add(offset.x, offset.y, offset.z);
			spawnParticles(bot, pos, axis, nozzle);
			return;
		}
	}

	private static void spawnParticles(MechaBotEntity bot, Vec3 pos, Vec3 axis, int nozzle) {
		var flame = axis.scale(0.16);
		bot.level().addParticle(ParticleTypes.FLAME, pos.x, pos.y, pos.z, flame.x, flame.y, flame.z);
		if ((bot.tickCount + bot.getId() + nozzle * 4) % 12 == 0) {
			var smoke = axis.scale(0.05);
			bot.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x, pos.y, pos.z, smoke.x, smoke.y, smoke.z);
		}
	}

}
