package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Duplicates a backpack through the gap portal, keeping the prototype's saved-data id and name.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public class BackpackCopyRecipe extends AbstractShapedSewingRecipe<BackpackCopyRecipe> {

	public BackpackCopyRecipe() {
		super(GLRecipes.BACKPACK_COPY.get());
	}

	@Override
	public ItemStack assemble(SewingInv inv, HolderLookup.Provider provider) {
		ItemStack proto = inv.prototype();
		ItemStack ans = new ItemStack(GLBlocks.KAPPA_BACKPACK.get().asItem());
		Component name = proto.get(DataComponents.CUSTOM_NAME);
		return GLBackpacks.copyIdentity(ans, GLBackpacks.getUuid(proto), name == null ? "" : name.getString());
	}

}
