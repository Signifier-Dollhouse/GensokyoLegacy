package dev.xkmc.gensokyolegacy.content.item.ingredient;

import dev.xkmc.gensokyolegacy.init.data.GLLang;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The thread a stray doll is stitched from, and the only thing that repairs a doll.
 */
public class MysticalThreadItem extends Item {

	public MysticalThreadItem(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
		list.add(GLLang.ItemLores.MYSTICAL_THREAD_LORE.get());
		list.add(GLLang.ItemCommon.REPAIR_DOLL.get());
	}

}
