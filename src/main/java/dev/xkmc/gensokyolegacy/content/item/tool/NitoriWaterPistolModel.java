package dev.xkmc.gensokyolegacy.content.item.tool;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;

/**
 * Item model for Nitori's pair: one flat icon for the gui and a pistol per hand, so the texture
 * follows the arm the renderer draws it in. separate_transforms picks a model by display context,
 * which is the only hook vanilla gives for a per-hand texture; the hand renderers only decide which
 * arm is which.
 *
 * @see "doc/design/item/nitori_water_pistol.md"
 */
public class NitoriWaterPistolModel {

	public static void model(DataGenContext<Item, NitoriWaterPistolItem> ctx, RegistrateItemModelProvider pvd) {
		var icon = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName()));
		var right = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_right"));
		// Third person copies vanilla's item/bow display, so the pair is held where a drawn bow is.
		right.transforms()
				.transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
				.rotation(-80, 270, -40)
				.translation(0, 2, -1)
				.scale(0.5F)
				.end().end();
		// The pair splits its sheet per hand: `_left` is the mirrored copy of `_right`, baked into
		// the texture, so the model needs no transform of its own.
		var left = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_left"));
		left.transforms()
				.transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
				.rotation(-80, 270, -40)
				.translation(0, 2, -1)
				.scale(0.5F)
				.end().end();
		pvd.getBuilder(ctx.getName())
				.customLoader(SeparateTransformsModelBuilder::begin)
				.base(right)
				.perspective(ItemDisplayContext.GUI, icon)
				.perspective(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, right)
				.perspective(ItemDisplayContext.FIRST_PERSON_LEFT_HAND, left)
				.perspective(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, right)
				.perspective(ItemDisplayContext.THIRD_PERSON_LEFT_HAND, left)
				.end();
	}

}
