package dev.xkmc.gensokyolegacy.content.item.devil;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;

/**
 * Item model generation for the scroll: a flat icon for every perspective except the hands, where the
 * Blockbench scroll is drawn instead. The enabled open scroll covers both hands, so both are empty
 * models and the layer draws instead ({@code DevilScrollLayer}).
 *
 * @see "doc/design/item/devils_scroll.md"
 */
public class DevilScrollModel {

	/**
	 * The hand-authored Blockbench closed scroll.
	 */
	private static final String HELD = "custom/devils_scroll_passive";

	public static void model(DataGenContext<Item, DevilScrollItem> ctx, RegistrateItemModelProvider pvd) {
		var root = pvd.getBuilder(ctx.getName());
		separate(root, pvd, "item/tool/devils_scroll", false);
		var enabled = pvd.getBuilder("item/" + ctx.getName() + "_enabled");
		separate(enabled, pvd, "item/tool/devils_scroll_superhuman", true);
		root.override()
				.predicate(GensokyoLegacy.loc("devils_scroll_enabled"), 1)
				.model(enabled)
				.end();
	}

	/**
	 * Icon for everything but the hands, the closed scroll for a passive hand, and an empty model
	 * where the layer draws instead.
	 */
	private static void separate(ItemModelBuilder builder, RegistrateItemModelProvider pvd,
								 String icon, boolean open) {
		var iconModel = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc(icon));
		var held = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile(pvd.modLoc(HELD)));
		var empty = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("item/air"));
		builder.customLoader(SeparateTransformsModelBuilder::begin)
				.base(iconModel)
				.perspective(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, open ? empty : held)
				.perspective(ItemDisplayContext.THIRD_PERSON_LEFT_HAND, open ? empty : held)
				.perspective(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, open ? empty : held)
				.perspective(ItemDisplayContext.FIRST_PERSON_LEFT_HAND, open ? empty : held)
				.end().guiLight(BlockModel.GuiLight.FRONT);
	}

}
