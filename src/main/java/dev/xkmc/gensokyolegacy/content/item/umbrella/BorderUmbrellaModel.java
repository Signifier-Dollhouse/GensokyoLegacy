package dev.xkmc.gensokyolegacy.content.item.umbrella;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import dev.xkmc.gensokyolegacy.content.item.umbrella.data.BorderUmbrellaMode;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;

/**
 * Item model generation for the border umbrella: one Blockbench geometry, two skins (plain and
 * fully-unlocked) in each of the closed and open states, plus a flat GUI icon per skin.
 *
 * @see "doc/design/item/border_umbrella.md"
 */
public class BorderUmbrellaModel {

	/**
	 * The hand-authored Blockbench geometry every skin parents to.
	 */
	private static final String GEOMETRY = "custom/border_umbrella";

	public static void model(DataGenContext<Item, BorderUmbrellaItem> ctx, RegistrateItemModelProvider pvd) {
		var base = pvd.getBuilder(ctx.getName());
		skin(base, pvd, "closed", "");
		skin(pvd.getBuilder("item/" + ctx.getName() + "_open"), pvd, "open", "_open");
		skin(pvd.getBuilder("item/" + ctx.getName() + "_upgraded"), pvd, "closed_upgraded", "_upgraded");
		skin(pvd.getBuilder("item/" + ctx.getName() + "_upgraded_open"), pvd, "open_upgraded", "_upgraded_open");
		// resolve() returns the first match of the reversed override list, so the last emitted
		// override wins: emit the two halves, then the combination that has to beat both
		override(base, pvd, "item/" + ctx.getName() + "_open", GensokyoLegacy.loc("umbrella_open"), 1);
		override(base, pvd, "item/" + ctx.getName() + "_upgraded", GensokyoLegacy.loc("umbrella_upgraded"), 1);
		base.override()
				.predicate(GensokyoLegacy.loc("umbrella_open"), 1)
				.predicate(GensokyoLegacy.loc("umbrella_upgraded"), 1)
				.model(pvd.getExistingFile(pvd.modLoc("item/" + ctx.getName() + "_upgraded_open")))
				.end();
		// wheel icons sit behind every held skin: a display stack is a fresh umbrella, so it is
		// closed and not upgraded, but it must never show the modelled hand
		var modes = BorderUmbrellaMode.values();
		for (int i = 0; i < modes.length; i++) {
			base.override()
					.predicate(GensokyoLegacy.loc("umbrella_display"), i + 1)
					.model(pvd.withExistingParent("item/umbrella_icon_" + modes[i].iconName(), "item/generated")
							.texture("layer0", pvd.modLoc("item/border_umbrella/border_umbrella_icon_" + modes[i].iconName())))
					.end();
		}
	}

	/**
	 * Turns {@code builder} into one held skin: the modelled umbrella as the base for every
	 * display, a flat icon for the GUI.
	 */
	private static void skin(ItemModelBuilder builder, RegistrateItemModelProvider pvd, String held, String iconSuffix) {
		var base = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile(pvd.modLoc(GEOMETRY)))
				.texture("0", pvd.modLoc("item/border_umbrella/border_umbrella_model_" + held));
		var gui = pvd.nested()
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc("item/border_umbrella/border_umbrella" + iconSuffix));
		builder.customLoader(SeparateTransformsModelBuilder::begin)
				.base(base)
				.perspective(ItemDisplayContext.GUI, gui)
				.end().guiLight(BlockModel.GuiLight.FRONT);
	}

	private static void override(ItemModelBuilder base, RegistrateItemModelProvider pvd,
								 String model, ResourceLocation predicate, float value) {
		base.override()
				.predicate(predicate, value)
				.model(pvd.getExistingFile(pvd.modLoc(model)))
				.end();
	}

}
