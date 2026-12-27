package dev.xkmc.gensokyolegacy.content.item.doll;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;

/**
 * Item model for the doll lance: a hand-authored Blockbench model with real elements — a 28-unit
 * polearm along +Z, which neither {@code handheld} nor {@code generated} can express — so it is the
 * base, GUI taking the 16x16 icon.
 *
 * @see "doc/design/doll/item.md"
 */
public class DollLanceModel {

	public static void model(DataGenContext<Item, DollLanceItem> ctx, RegistrateItemModelProvider pvd) {
		var base = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/doll_lance")));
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
