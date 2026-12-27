package dev.xkmc.gensokyolegacy.content.item.character;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;

/**
 * Item model for the fairy garland: the flat icon everywhere but the head slot, which is empty.
 */
public class FairyGarlandModel {

	public static void model(DataGenContext<Item, FairyGarlandItem> ctx, RegistrateItemModelProvider pvd) {
		var base = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc("item/curio/fairy_garland"));
		// the hat itself comes from the ModelPart layer: an empty head model keeps
		// CustomHeadLayer from drawing the flat icon through the hollow ring
		var garland = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("block/block"));
		pvd.getBuilder(ctx.getName())
				.customLoader(SeparateTransformsModelBuilder::begin)
				.base(base)
				.perspective(ItemDisplayContext.HEAD, garland)
				.end().guiLight(BlockModel.GuiLight.FRONT);
	}

}
