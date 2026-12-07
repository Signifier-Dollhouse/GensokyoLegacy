package dev.xkmc.gensokyolegacy.content.client.model;

import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The fairy garland: a single 9.2 x 3.2 x 9.2 box worn around the top of the head.
 * The sheet is laid out for the vanilla box unwrap, so one cube at {@code texOffs(0, 0)} is enough.
 */
public class FairyGarlandHatModel {

	public static final ModelLayerLocation FAIRY_GARLAND = new ModelLayerLocation(
			GensokyoLegacy.loc("fairy_garland_hat"), "main");

	// wreath bounds in head space: the blockbench box, centred and lifted onto the head
	private static final float X = -4.6F, Y = -8.1F, Z = -4.6F;
	private static final float W = 9.2F, H = 3.2F, D = 9.2F;

	public static LayerDefinition createHat() {
		MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		PartDefinition head = mesh.getRoot().getChild("head");
		head.addOrReplaceChild("hat", CubeListBuilder.create()
						.texOffs(0, 0).addBox(X, Y, Z, W, H, D),
				PartPose.offset(0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
	}

}
