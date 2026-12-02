package dev.xkmc.gensokyolegacy.content.block.functional.grill.overlay;

import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillBlock;
import dev.xkmc.gensokyolegacy.content.block.functional.grill.GrillBlockEntity;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.block.GLBlocks;
import dev.xkmc.l2library.base.overlay.OverlayUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.List;

/**
 * Look-at overlay: hovering a priced item on a grill shows what it is and what Mystia charges for it.
 *
 * @see "doc/design/item/grill.md"
 */
public class GrillOfferOverlay implements IGuiOverlay {

	@Override
	public void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
		var mc = Minecraft.getInstance();
		if (mc.screen != null || mc.player == null || mc.level == null) return;
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getDirection() != Direction.UP) return;
		var pos = hit.getBlockPos();
		if (!mc.level.getBlockState(pos).is(GLBlocks.GRILL.get())) return;
		if (!(mc.level.getBlockEntity(pos) instanceof GrillBlockEntity be)) return;
		int slot = GrillBlock.slotAt(mc.level.getBlockState(pos), pos, hit);
		ItemStack stack = be.stacks[slot];
		int price = be.prices[slot];
		if (stack.isEmpty() || price <= 0) return;
		List<ClientTooltipComponent> tip = List.of(new GrillOfferTooltip(stack, price, be.offerItems[slot]));
		// right half: left edge at 60% of the width, quarter-screen wrap; -1 keeps the
		// default vertical centering.
		new OverlayUtil(g, Math.round(g.guiWidth() * 0.6f), -1, Math.round(g.guiWidth() * 0.25f))
				.renderTooltipInternal(mc.font, tip);
	}

	/**
	 * One icon and two lines: the item with its count, then the coins for the advertised amount.
	 */
	public record GrillOfferTooltip(ItemStack stack, int price, int items) implements ClientTooltipComponent {

		@Override
		public int getHeight() {
			return 20;
		}

		@Override
		public int getWidth(Font font) {
			return 18 + Math.max(font.width(stack.getHoverName()), font.width(priceText()));
		}

		@Override
		public void renderImage(Font font, int mx, int my, GuiGraphics g) {
			g.renderItem(stack, mx, my + 2, 0);
			g.renderItemDecorations(font, stack, mx, my + 2);
			g.drawString(font, stack.getHoverName(), mx + 18, my + 1, 0xFFFFFF, true);
			g.drawString(font, priceText(), mx + 18, my + 11, 0xFFAA00, true);
		}

		private Component priceText() {
			return GLLang.Grill.PRICE.get(price, items);
		}

	}

}
