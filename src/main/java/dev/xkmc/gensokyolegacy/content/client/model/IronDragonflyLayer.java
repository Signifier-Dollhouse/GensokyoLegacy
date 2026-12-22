package dev.xkmc.gensokyolegacy.content.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackFlight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

/**
 * Draws the iron dragonfly above a worn backpack through geckolib's {@link GeoRenderer} pipeline, the way
 * {@link IceWingsLayer} draws wings. The rotor clip runs only while the wearer is creative flying.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class IronDragonflyLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M>
		implements GeoRenderer<IronDragonflyAnimatable> {

	private final IronDragonflyModel model = new IronDragonflyModel();
	private final IronDragonflyAnimatable animatable = new IronDragonflyAnimatable();

	public IronDragonflyLayer(RenderLayerParent<T, M> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffer, int light, T entity, float limbSwing,
					   float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
					   float headPitch) {
		if (!BackpackFlight.hasDragonfly(entity)) return;
		if (entity.isInvisible() && !Minecraft.getInstance().shouldEntityAppearGlowing(entity)) return;
		// baked first: the bones do not exist for the animation controller until this has run
		BakedGeoModel baked = model.getBakedModel(model.getModelResource(animatable));
		boolean flying = entity instanceof Player player && isFlying(player);
		AnimationState<IronDragonflyAnimatable> state = new AnimationState<>(animatable, limbSwing,
				limbSwingAmount, partialTick, flying);
		// keyed by wearer, so one flying player does not spin the rotor on everyone else drawn by this layer
		model.handleAnimations(animatable, entity.getUUID().hashCode(), state);
		pose.pushPose();
		getParentModel().body.translateAndRotate(pose);
		// the backpack sits at y 0.32 in these units; the rig stands on top of it
		pose.translate(0, 0F, 0.4F);
		float r = 1;
		pose.scale(r, -r, -r);
		ResourceLocation texture = model.getTextureResource(animatable);
		RenderType renderType = getRenderType(animatable, texture, buffer, partialTick);
		this.actuallyRender(pose, animatable, baked, renderType, buffer, buffer.getBuffer(renderType),
				false, partialTick, light, LivingEntityRenderer.getOverlayCoords(entity, 0),
				1F, 1F, 1F, 1F);
		pose.popPose();
	}

	/**
	 * The owner gets the abilities packet; remote players do not, so their no-packet flight flag is
	 * never set. Approximate remote flight by being airborne outside elytra, water and vehicles.
	 */
	private static boolean isFlying(Player player) {
		if (player instanceof LocalPlayer) return player.getAbilities().flying;
		return !player.onGround() && !player.isFallFlying() && !player.isInWater()
				&& !player.isPassenger() && !player.onClimbable();
	}

	@Override
	public IronDragonflyModel getGeoModel() {
		return model;
	}

	@Override
	public IronDragonflyAnimatable getAnimatable() {
		return animatable;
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
	public void updateAnimatedTextureFrame(IronDragonflyAnimatable animatable) {
	}

}
