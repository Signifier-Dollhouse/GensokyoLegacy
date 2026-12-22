package dev.xkmc.gensokyolegacy.content.item.talisman.kinds;

import dev.xkmc.gensokyolegacy.content.item.talisman.core.TalismanContext;
import dev.xkmc.gensokyolegacy.content.item.talisman.core.TalismanPaperItem;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class HealTalisman extends TalismanPaperItem {

	public HealTalisman(Properties p, int durability, int color, GLLang.LangEntry name) {
		super(p, durability, color, name);
	}

	@Override
	public boolean test(LivingEntity le) {
		return needsHeal(le);
	}

	/**
	 * What a heal talisman is for: an entity that is alive and at or below 70% health. Static and
	 * paper-free on purpose — a doll host must answer "is anyone worth a talisman?" before it
	 * holds one, and that question is about the target, not the paper.
	 */
	public static boolean needsHeal(LivingEntity le) {
		return le.isAlive() && le.getHealth() <= le.getMaxHealth() * 0.7f;
	}

	@Override
	public void trigger(TalismanContext ctx) {
		LivingEntity le = ctx.target();
		le.heal(le.getMaxHealth() * 0.3f);
		ctx.addCooldown(100);
		ctx.hurtItem();
	}

	@Override
	protected void appendTalismanDesc(ItemStack stack, List<Component> list) {
		list.add(GLLang.Talisman.HEAL.get(30));
		list.add(GLLang.Talisman.EQUIP.get());
	}

}