package dev.xkmc.gensokyolegacy.content.block.functional.sewing.recipe;

import dev.xkmc.gensokyolegacy.content.block.functional.sewing.SewingInv;
import dev.xkmc.gensokyolegacy.content.item.backpack.GLBackpacks;
import dev.xkmc.gensokyolegacy.init.registrate.GLRecipes;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.l2serial.serialization.SerialClass;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Duplicates a backpack through the gap portal, keeping the prototype's saved-data id and name.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
@SerialClass
public class BackpackCopyRecipe extends AbstractShapedSewingRecipe<BackpackCopyRecipe> {

	public BackpackCopyRecipe(ResourceLocation id) {
		super(id, GLRecipes.BACKPACK_COPY.get());
	}

	@Override
	public ItemStack assemble(SewingInv inv, RegistryAccess provider) {
		ItemStack proto = inv.prototype();
		ItemStack ans = new ItemStack(GLBlocks.KAPPA_BACKPACK.get().asItem());
		Component name = proto.getHoverName();
		return GLBackpacks.copyIdentity(ans, GLBackpacks.getUuid(proto), name == null ? "" : name.getString());
	}

}
