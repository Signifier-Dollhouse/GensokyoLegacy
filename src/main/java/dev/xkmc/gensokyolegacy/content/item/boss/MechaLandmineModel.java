package dev.xkmc.gensokyolegacy.content.item.boss;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/**
 * Item model for the landmine: the block model, with a custom_model_data override for the armed player-like state.
 */
public class MechaLandmineModel {

	public static void model(DataGenContext<Item, MechaLandmineItem> ctx, RegistrateItemModelProvider pvd) {
		pvd.withExistingParent(ctx.getName(), pvd.modLoc("block/mecha_landmine"))
				.override().predicate(ResourceLocation.withDefaultNamespace("custom_model_data"), 1)
				.model(new ModelFile.UncheckedModelFile(pvd.modLoc("block/mecha_landmine_player")))
				.end();
	}

}
