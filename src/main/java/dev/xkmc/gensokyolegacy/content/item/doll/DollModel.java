package dev.xkmc.gensokyolegacy.content.item.doll;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/**
 * Two-layer doll item model: layer0 is the base doll, layer1 is the tint overlay colored by the
 * item's {@code DyeColor} (via {@link DollItem#getColor}).
 */
public class DollModel {

	public static void model(DataGenContext<Item, DollItem> ctx, RegistrateItemModelProvider pvd) {
		pvd.getBuilder(ctx.getName())
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", pvd.modLoc("item/doll/doll0"))
				.texture("layer1", pvd.modLoc("item/doll/doll1"));
	}

}
