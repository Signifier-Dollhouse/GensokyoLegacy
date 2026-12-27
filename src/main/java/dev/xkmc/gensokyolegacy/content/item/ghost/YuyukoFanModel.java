package dev.xkmc.gensokyolegacy.content.item.ghost;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.world.item.Item;

import java.util.Locale;

/**
 * Item model for Yuyuko's fan: one held model per mode plus flat icon models for the wheel.
 */
public class YuyukoFanModel {

	public static void model(DataGenContext<Item, YuyukoFanItem> ctx, RegistrateItemModelProvider pvd) {
		var base = pvd.handheld(ctx, pvd.modLoc("item/yuyuko_fan/" + ctx.getName()));
		var modes = YuyukoFanMode.values();
		for (int i = 0; i < modes.length; i++) {
			String name = modes[i].name().toLowerCase(Locale.ROOT);
			base.override()
					.predicate(GensokyoLegacy.loc("yuyuko_fan_mode"), i)
					.model(pvd.withExistingParent("item/yuyuko_fan_" + name, "item/handheld")
							.texture("layer0", pvd.modLoc("item/yuyuko_fan/" + modes[i].textureName())))
					.end();
		}
		// last in the file: vanilla bakes overrides in reverse, so icon stacks match these first
		for (int i = 0; i < modes.length; i++) {
			base.override()
					.predicate(GensokyoLegacy.loc("yuyuko_fan_display"), i + 1)
					.model(pvd.withExistingParent("item/yuyuko_fan_icon_" + modes[i].iconName(), "item/generated")
							.texture("layer0", pvd.modLoc("item/yuyuko_fan/" + modes[i].iconName() + "_icon")))
					.end();
		}
	}

}
