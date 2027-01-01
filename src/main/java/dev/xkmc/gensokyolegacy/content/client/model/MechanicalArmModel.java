package dev.xkmc.gensokyolegacy.content.client.model;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * The mechanical arm rig, drawn around a worn backpack by {@link MechanicalArmRenderer}. The
 * renderer passes the empty or holding texture explicitly per arm.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class MechanicalArmModel extends GeoModel<MechanicalArmAnimatable> {

	@Override
	public ResourceLocation getModelResource(MechanicalArmAnimatable animatable) {
		return GensokyoLegacy.loc("geo/mechanical_arm.geo.json");
	}

	@Override
	public ResourceLocation getTextureResource(MechanicalArmAnimatable animatable) {
		return GensokyoLegacy.loc("textures/geo/mechanical_arm_empty.png");
	}

	@Override
	public ResourceLocation getAnimationResource(MechanicalArmAnimatable animatable) {
		return GensokyoLegacy.loc("animations/mechanical_arm.animation.json");
	}

}
