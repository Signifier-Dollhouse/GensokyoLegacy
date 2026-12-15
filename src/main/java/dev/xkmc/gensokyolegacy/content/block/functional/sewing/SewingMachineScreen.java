package dev.xkmc.gensokyolegacy.content.block.functional.sewing;

import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.l2core.base.menu.base.BaseContainerScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Sewing machine window; the sprite carries the slots and the grid-to-result arrow.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class SewingMachineScreen extends BaseContainerScreen<SewingMachineMenu> {

	private static final int VEIL = 0x80808080;

	public SewingMachineScreen(SewingMachineMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
	}

	@Override
	protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
		getRenderer().start(g);
	}

	/**
	 * The empty thread slot shows a dimmed mystical thread so the slot reads without a label.
	 */
	@Override
	protected void renderSlot(GuiGraphics g, Slot slot) {
		if (SewingMachineMenu.THREAD < menu.slots.size()
				&& slot == menu.slots.get(SewingMachineMenu.THREAD) && slot.getItem().isEmpty()) {
			g.renderFakeItem(GLItems.MYSTICAL_THREAD.asStack(), slot.x, slot.y);
			g.fillGradient(RenderType.guiOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16, VEIL, VEIL, 0);
			return;
		}
		super.renderSlot(g, slot);
	}

}
