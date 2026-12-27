package dev.xkmc.gensokyolegacy.content.item.character;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;

/**
 * Item model for Koishi's hat: the flat icon everywhere but the head slot, which draws the modelled hat.
 */
public class KoishiHatModel {

	public static void model(DataGenContext<Item, KoishiHatItem> ctx, RegistrateItemModelProvider pvd) {
		var base = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc("item/curio/" + ctx.getName()));
		var headModel = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile(pvd.modLoc("custom/koishi_hat_head")));
		pvd.getBuilder(ctx.getName())
				.customLoader(SeparateTransformsModelBuilder::begin)
				.base(base)
				.perspective(ItemDisplayContext.HEAD, headModel)
				.end().guiLight(BlockModel.GuiLight.FRONT);
	}

}
