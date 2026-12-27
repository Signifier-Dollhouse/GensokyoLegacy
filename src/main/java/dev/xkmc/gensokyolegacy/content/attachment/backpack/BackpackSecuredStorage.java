package dev.xkmc.gensokyolegacy.content.attachment.backpack;

import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import net.minecraft.world.item.ItemStack;

/**
 * Secured storage uses the same content and stacking rules as open storage without tank columns.
 */
public class BackpackSecuredStorage extends BackpackSectionStorage {

	public BackpackSecuredStorage(BackpackStorage storage) {
		super(storage, BackpackSection.SECURED);
	}

	@Override
	protected boolean accepts(int index, ItemStack stack) {
		return GLBackpacks.isValidContent(stack);
	}

}
