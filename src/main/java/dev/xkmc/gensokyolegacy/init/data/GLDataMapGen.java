package dev.xkmc.gensokyolegacy.init.data;

import com.tterrag.registrate.providers.RegistrateDataMapProvider;
import dev.xkmc.gensokyolegacy.content.attachment.character.CharacterSkins;
import dev.xkmc.gensokyolegacy.content.block.deco.donation.DonationBoxData;
import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillPrice;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.structure.GLStructureGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLEffects;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.gensokyolegacy.init.registrate.GLMisc;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLFurniture;
import dev.xkmc.l2tabs.init.L2Tabs;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.stream.Stream;

public class GLDataMapGen {

	public static void dataMapGen(RegistrateDataMapProvider pvd) {
		GLStructureGen.dataMap(pvd);
		donation(pvd);
		grill(pvd);
		skins(pvd);
		var icon = pvd.builder(L2Tabs.ICON.reg());
		icon.add(GLMisc.QUEST_TAB.id(), Items.BOOK, false);
		icon.add(GLMisc.BACKPACK_TAB_OPEN.id(), Items.BARREL, false);
		icon.add(GLMisc.BACKPACK_TAB_SECURED.id(), Items.SHULKER_BOX, false);
		icon.add(GLMisc.BACKPACK_TAB_GADGET.id(), Items.ANVIL, false);
		icon.add(GLMisc.BACKPACK_TAB_CONSUMABLE.id(), GLItems.DOLL.asItem(), false);
		icon.add(GLMisc.BACKPACK_TAB_UPGRADE.id(), Items.BUCKET, false);
		icon.add(GLMisc.KAPPA_TAB_OPEN.id(), Items.BARREL, false);
		icon.add(GLMisc.KAPPA_TAB_UPGRADE.id(), Items.BUCKET, false);
		var order = pvd.builder(L2Tabs.ORDER.reg());
		order.add(GLMisc.QUEST_TAB.id(), 3750, false);
		order.add(GLMisc.BACKPACK_TAB_OPEN.id(), 0, false);
		order.add(GLMisc.BACKPACK_TAB_SECURED.id(), 1, false);
		order.add(GLMisc.BACKPACK_TAB_GADGET.id(), 2, false);
		order.add(GLMisc.BACKPACK_TAB_CONSUMABLE.id(), 3, false);
		order.add(GLMisc.BACKPACK_TAB_UPGRADE.id(), 4, false);
		order.add(GLMisc.KAPPA_TAB_OPEN.id(), 0, false);
		order.add(GLMisc.KAPPA_TAB_UPGRADE.id(), 1, false);
	}

	private static void donation(RegistrateDataMapProvider pvd) {
		var reg = pvd.builder(GLMeta.DONATION_DATA.reg());
		reg.add(GLFurniture.DONATION_BOX, new DonationBoxData(GLStructureGen.HAKUREI_SHRINE, List.of(
				effect(GLEffects.LOOTING, 1),
				effect(GLEffects.SPIRITUAL, 1),
				effect(GLEffects.HAKUREI_BLESS, 1),
				effect(MobEffects.DAMAGE_RESISTANCE, 1))), false);
		reg.add(GLFurniture.MYOUREN_DONATION_BOX, new DonationBoxData(GLStructureGen.MYOUREN_TEMPLE, List.of(
				effect(GLEffects.SPIRITUAL, 1),
				effect(GLEffects.LIVELY, 1),
				effect(MobEffects.MOVEMENT_SPEED, 2))), false);
	}

	private static DonationBoxData.DonationEffect effect(Holder<MobEffect> effect, int level) {
		return new DonationBoxData.DonationEffect(effect, level, 1);
	}

	/**
	 * Outfit sheets a character rolls through, one per game day. The first entry is the default skin.
	 */
	private static void skins(RegistrateDataMapProvider pvd) {
		var reg = pvd.builder(GLMeta.SKIN_DATA.reg());
		reg.add(GLEntities.REIMU.getKey(), skins("reimu", "reimu_th175"), false);
		reg.add(GLEntities.MARISA.getKey(), skins("marisa", "marisa_th16", "marisa_th175"), false);
		reg.add(GLEntities.IZAYOI_SAKUYA.getKey(), skins("sakuya", "sakuya_th6"), false);
	}

	private static CharacterSkins skins(String... names) {
		return new CharacterSkins(Stream.of(names)
				.map(name -> GensokyoLegacy.loc("textures/geo/" + name + ".png"))
				.toList());
	}

	/**
	 * What Mystia charges for the foods she puts on a grill: {@code GrillPrice(coins, items)}.
	 */
	private static void grill(RegistrateDataMapProvider pvd) {
		var reg = pvd.builder(GLMeta.MYSTIA_GRILL_PRICE.reg());
		reg.add(GLItems.GRILLED_MUSHROOM, new GrillPrice(1, 4), false);
		reg.add(GLItems.GRILLED_SQUID, new GrillPrice(1, 3), false);
		reg.add(GLItems.GRILLED_LAMPREY, new GrillPrice(1, 2), false);
	}

}
