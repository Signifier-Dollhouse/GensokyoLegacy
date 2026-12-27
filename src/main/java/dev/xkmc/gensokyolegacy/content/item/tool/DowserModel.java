package dev.xkmc.gensokyolegacy.content.item.tool;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.world.item.Item;

import java.util.Locale;

/**
 * Item model for the dowser: one handheld base with one override per half it can point to.
 */
public class DowserModel {

	public static void model(DataGenContext<Item, Dowser> ctx, RegistrateItemModelProvider pvd) {
		var base = pvd.handheld(ctx, pvd.modLoc("item/tool/" + ctx.getName()));
		// both halves are the same item: the component picks the model, emitted ascending for the bake
		for (var half : DowserHalf.values()) {
			String name = half.name().toLowerCase(Locale.ROOT);
			base.override()
					.predicate(GensokyoLegacy.loc("dowser_half"), half.ordinal() + 1)
					.model(pvd.withExistingParent("item/" + ctx.getName() + "_" + name, "item/handheld")
							.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_" + name)))
					.end();
		}
	}

}
