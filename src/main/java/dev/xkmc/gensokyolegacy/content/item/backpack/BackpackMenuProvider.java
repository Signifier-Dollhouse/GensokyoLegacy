package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.init.registrate.GLMisc;
import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Menu provider carrying the kind and page, rebuilt with {@link #withPage} on a page switch.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public record BackpackMenuProvider(@Nullable PlayerSlot<?> slot, @Nullable BlockPos pos,
								   @Nullable UUID id, BackpackKind kind, BackpackPage page) implements MenuProvider {

	public static BackpackMenuProvider item(PlayerSlot<?> slot, UUID id, BackpackKind kind) {
		return new BackpackMenuProvider(slot, null, id, kind, BackpackPage.OPEN);
	}

	public static BackpackMenuProvider block(BlockPos pos, UUID id, BackpackKind kind) {
		return new BackpackMenuProvider(null, pos, id, kind, BackpackPage.OPEN);
	}

	public BackpackMenuProvider withPage(BackpackPage page) {
		return new BackpackMenuProvider(slot, pos, id, kind, page);
	}

	@Override
	public Component getDisplayName() {
		return kind == BackpackKind.KAPPA ? kind.openLabel() : page.title();
	}

	@Override
	public AbstractContainerMenu createMenu(int wid, Inventory inv, Player player) {
		return new BackpackMenu(GLMisc.NITORI_BACKPACK.get(), wid, inv, slot, pos, id, kind, page);
	}

	public static void open(ServerPlayer sp, PlayerSlot<?> slot, BackpackPage page, BackpackKind kind) {
		ItemStack stack = slot.getItem(sp);
		UUID id = GLBackpacks.ensureUuid(stack);
		open(sp, item(slot, id, kind).withPage(page));
	}

	public static void open(ServerPlayer sp, BlockPos pos, UUID id, BackpackPage page, BackpackKind kind) {
		open(sp, block(pos, id, kind).withPage(page));
	}

	static void open(ServerPlayer sp, BackpackMenuProvider provider) {
		NetworkHooks.openScreen(sp, provider, buf -> {
			buf.writeByte(provider.kind().ordinal());
			buf.writeByte(provider.page().ordinal());
		});
	}

}
