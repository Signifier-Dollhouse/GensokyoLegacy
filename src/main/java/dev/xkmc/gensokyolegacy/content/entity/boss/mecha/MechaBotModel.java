package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaActionController;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.MechaBotRig;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/** One rig and one animation sheet for all phases; the texture follows the synced phase. */
public class MechaBotModel extends DefaultedEntityGeoModel<MechaBotEntity> {

	public MechaBotModel() {
		super(GensokyoLegacy.loc("mecha_bot"));
	}

	private final ResourceLocation model = GensokyoLegacy.loc("geo/mecha.geo.json");
	private final ResourceLocation animations = GensokyoLegacy.loc("animations/mecha.animation.json");
	private final ResourceLocation[] textures = {
			GensokyoLegacy.loc("textures/geo/mecha_phase_1.png"),
			GensokyoLegacy.loc("textures/geo/mecha_phase_2.png"),
			GensokyoLegacy.loc("textures/geo/mecha_phase_3.png")
	};

	@Override
	public ResourceLocation getModelResource(MechaBotEntity animatable) {
		return model;
	}

	@Override
	public ResourceLocation getTextureResource(MechaBotEntity animatable) {
		return textures[Math.min(animatable.syncedPhase(), textures.length - 1)];
	}

	@Override
	public ResourceLocation getAnimationResource(MechaBotEntity animatable) {
		return animations;
	}

	@Override
	public void setCustomAnimations(MechaBotEntity bot, long instanceId, AnimationState<MechaBotEntity> state) {
		var manager = bot.animCache().getManagerForId(instanceId);
		var controller = manager.getAnimationControllers().get(MechaBotRig.ONE_SHOT_CONTROLLER);
		if (controller instanceof MechaActionController<?> action)
			action.blend(getAnimationProcessor().getRegisteredBones(), state.getAnimationTick());
	}

}
