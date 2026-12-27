package dev.xkmc.gensokyolegacy.content.item.tool;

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
 * Item model for Nitori's pair: a generic icon when not held and a pistol per hand, switched by the
 * {@code nitori_water_pistol_hand} override predicate.
 *
 * @see "doc/design/item/nitori_water_pistol.md"
 */
public class NitoriWaterPistolModel {

	public static void model(DataGenContext<Item, NitoriWaterPistolItem> ctx, RegistrateItemModelProvider pvd) {
		var root = pvd.getBuilder(ctx.getName());
		skin(root, pvd, ctx.getName() + "_right", ctx.getName());
		var right = pvd.getBuilder("item/" + ctx.getName() + "_right");
		skin(right, pvd, ctx.getName() + "_right", ctx.getName() + "_right");
		var left = pvd.getBuilder("item/" + ctx.getName() + "_left");
		skin(left, pvd, ctx.getName() + "_left", ctx.getName() + "_left");
		// resolve() returns the first match of the reversed override list, so the last emitted
		// override wins: emit main hand (1) before off hand (2).
		root.override()
				.predicate(GensokyoLegacy.loc("nitori_water_pistol_hand"), 1)
				.model(pvd.getExistingFile(pvd.modLoc("item/" + ctx.getName() + "_right")))
				.end();
		root.override()
				.predicate(GensokyoLegacy.loc("nitori_water_pistol_hand"), 2)
				.model(pvd.getExistingFile(pvd.modLoc("item/" + ctx.getName() + "_left")))
				.end();
	}

	/**
	 * Turns {@code builder} into one skin: the held sprite for the hands and the icon sprite for the
	 * GUI, so the hand texture does not leak into the inventory icon.
	 */
	private static void skin(ItemModelBuilder builder, RegistrateItemModelProvider pvd, String held, String icon) {
		var heldModel = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc("item/tool/" + held));
		// Third person copies vanilla's item/bow display, so the pair is held where a drawn bow is.
		heldModel.transforms()
				.transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
				.rotation(-80, 270, -40)
				.translation(0, 2, -1)
				.scale(0.5F)
				.end().end();
		var gui = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc("item/tool/" + icon));
		builder.customLoader(SeparateTransformsModelBuilder::begin)
				.base(heldModel)
				.perspective(ItemDisplayContext.GUI, gui)
				.end().guiLight(BlockModel.GuiLight.FRONT);
	}

}
