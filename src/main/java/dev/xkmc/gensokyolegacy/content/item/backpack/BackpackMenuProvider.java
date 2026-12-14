package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.init.registrate.GLMisc;
import dev.xkmc.l2menustacker.screen.source.PlayerSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Menu provider carrying the page, rebuilt with {@link #withPage} on a tab switch.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public record BackpackMenuProvider(@Nullable PlayerSlot<?> slot, @Nullable BlockPos pos,
								   @Nullable UUID id, BackpackPage page) implements MenuProvider {

	public static BackpackMenuProvider item(PlayerSlot<?> slot, UUID id) {
		return new BackpackMenuProvider(slot, null, id, BackpackPage.OPEN);
	}

	public static BackpackMenuProvider block(BlockPos pos, UUID id) {
		return new BackpackMenuProvider(null, pos, id, BackpackPage.OPEN);
	}

	public BackpackMenuProvider withPage(BackpackPage page) {
		return new BackpackMenuProvider(slot, pos, id, page);
	}

	@Override
	public Component getDisplayName() {
		return page.title();
	}

	@Override
	public AbstractContainerMenu createMenu(int wid, Inventory inv, Player player) {
		return new BackpackMenu(GLMisc.NITORI_BACKPACK.get(), wid, inv, slot, pos, id, page);
	}

	public static void open(ServerPlayer sp, PlayerSlot<?> slot, BackpackPage page) {
		ItemStack stack = slot.getItem(sp);
		UUID id = GLBackpacks.ensureUuid(stack);
		open(sp, item(slot, id).withPage(page));
	}

	public static void open(ServerPlayer sp, BlockPos pos, UUID id, BackpackPage page) {
		open(sp, block(pos, id).withPage(page));
	}

	private static void open(ServerPlayer sp, BackpackMenuProvider provider) {
		sp.openMenu(provider, buf -> buf.writeByte(provider.page().ordinal()));
	}

}
