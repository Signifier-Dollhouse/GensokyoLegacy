package dev.xkmc.gensokyolegacy.content.item.boss;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import net.minecraft.world.item.Item;

/** Item model wrapper over the hand-authored bullet geometry used as the projectile model. */
public class MechaBulletModel {

	public static void model(DataGenContext<Item, MechaBulletItem> ctx, RegistrateItemModelProvider pvd) {
		pvd.withExistingParent(ctx.getName(), pvd.modLoc("custom/" + ctx.getName()));
	}

}
