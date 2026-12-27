package dev.xkmc.gensokyolegacy.content.item.tool;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;

/**
 * 3D model hand-written in models/custom, so only wire up the parent here. SeparateTransformsModelBuilder
 * with gui_light: front is the modelled dagger (every display but the gui), the gui the flat 16x16 icon.
 *
 * @see "doc/design/item/dagger_glove.md"
 */
public class IronDaggerModel {

	public static void model(DataGenContext<Item, IronDaggerItem> ctx, RegistrateItemModelProvider pvd) {
		var base = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/" + ctx.getName())));
		var guiModel = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_icon"));
		pvd.getBuilder(ctx.getName())
				.customLoader(SeparateTransformsModelBuilder::begin)
				.base(base)
				.perspective(ItemDisplayContext.GUI, guiModel)
				.end().guiLight(BlockModel.GuiLight.FRONT);
	}

}
