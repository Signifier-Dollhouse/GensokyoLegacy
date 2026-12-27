package dev.xkmc.gensokyolegacy.content.item.nue;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;

/**
 * Item model for the trident: a hand-authored Blockbench model in the hand and the 16x16 icon in the gui.
 *
 * @see "doc/design/item/nue_trident.md"
 */
public class NueTridentModel {

	public static void model(DataGenContext<Item, NueTridentItem> ctx, RegistrateItemModelProvider pvd) {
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
