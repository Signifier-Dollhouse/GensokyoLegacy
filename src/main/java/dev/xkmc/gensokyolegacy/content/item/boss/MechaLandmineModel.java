package dev.xkmc.gensokyolegacy.content.item.boss;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import net.minecraft.world.item.Item;

/** Item model for the landmine: the block model, whose animated texture alternates the two frames. */
public class MechaLandmineModel {

	public static void model(DataGenContext<Item, MechaLandmineItem> ctx, RegistrateItemModelProvider pvd) {
		pvd.withExistingParent(ctx.getName(), pvd.modLoc("block/mecha_landmine"));
	}

}
