package dev.xkmc.gensokyolegacy.content.item.tool;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.world.item.Item;

/**
 * Item model for the fishing rod: the rod and its cast model, swapped by the vanilla {@code cast} predicate.
 */
public class MystiaFishingRodModel {

	public static void model(DataGenContext<Item, MystiaFishingRodItem> ctx, RegistrateItemModelProvider pvd) {
		var base = pvd.withExistingParent("item/" + ctx.getName(), "item/handheld_rod")
				.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName()));
		base.override()
				.predicate(GensokyoLegacy.loc("cast"), 1)
				.model(pvd.withExistingParent("item/" + ctx.getName() + "_cast", "item/handheld_rod")
						.texture("layer0", pvd.modLoc("item/tool/" + ctx.getName() + "_cast")))
				.end();
	}

}
