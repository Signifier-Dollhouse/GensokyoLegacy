package dev.xkmc.gensokyolegacy.content.block.functional.sewing;

import dev.xkmc.gensokyolegacy.content.item.common.SlotOverlayScreen;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.l2library.base.menu.base.BaseContainerScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Sewing machine window; the sprite carries the slots, the grid-to-result arrow and the bottle.
 *
 * @see "doc/design/item/sewing_machine.md"
 */
public class SewingMachineScreen extends BaseContainerScreen<SewingMachineMenu> implements SlotOverlayScreen {

	private static final int VEIL = 0x80808080;

	public SewingMachineScreen(SewingMachineMenu menu, Inventory inv, Component title) {
		super(menu, inv, title);
	}

	@Override
	protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
		SewingMachineMenu.MANAGER.get().getRenderer(this).start(g);
	}

	/**
	 * The empty thread slot shows a dimmed mystical thread so the slot reads without a label; a
	 * grid-matching recipe that lacks an extra shows its result dimmed the same way. The slot that
	 * has to be filled is outlined in red. The hexbrew slot's bottle is painted into the background.
	 */
	@Override
	public boolean renderSlotBefore(GuiGraphics g, Slot slot) {
		SewingMachineMenu.Missing missing = menu.getMissing();
		if (SewingMachineMenu.THREAD < menu.slots.size()
				&& slot == menu.slots.get(SewingMachineMenu.THREAD) && slot.getItem().isEmpty()) {
			g.renderFakeItem(GLItems.MYSTICAL_THREAD.asStack(), slot.x, slot.y);
			veil(g, slot);
			if (slot == hintSlot(missing)) outline(g, slot);
			return true;
		}
		if (missing != SewingMachineMenu.Missing.NONE
				&& slot == menu.slots.get(SewingMachineMenu.RESULT) && !slot.getItem().isEmpty()) {
			g.renderFakeItem(slot.getItem(), slot.x, slot.y);
			veil(g, slot);
			if (slot == hintSlot(missing)) outline(g, slot);
			return true;
		}
		return false;
	}

	@Override
	public void renderSlotAfter(GuiGraphics g, Slot slot) {
		if (slot == hintSlot(menu.getMissing())) outline(g, slot);
	}

	private static void veil(GuiGraphics g, Slot slot) {
		g.fillGradient(RenderType.guiOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16, VEIL, VEIL, 0);
	}

	private static void outline(GuiGraphics g, Slot slot) {
		int c = 0xFFFF5555;
		g.fill(slot.x, slot.y, slot.x + 16, slot.y + 1, c);
		g.fill(slot.x, slot.y + 15, slot.x + 16, slot.y + 16, c);
		g.fill(slot.x, slot.y, slot.x + 1, slot.y + 16, c);
		g.fill(slot.x + 15, slot.y, slot.x + 16, slot.y + 16, c);
	}

	@Override
	protected void renderTooltip(GuiGraphics g, int mx, int my) {
		SewingMachineMenu.Missing missing = menu.getMissing();
		Slot hint = hintSlot(missing);
		if (hint != null && hoveredSlot != null
				&& (hoveredSlot == hint || hoveredSlot == menu.slots.get(SewingMachineMenu.RESULT))) {
			g.renderTooltip(font, missingText(missing), mx, my);
			return;
		}
		super.renderTooltip(g, mx, my);
	}

	/**
	 * The slot the player has to fill, or {@code null} when nothing is missing.
	 */
	private Slot hintSlot(SewingMachineMenu.Missing missing) {
		int index = switch (missing) {
			case THREAD_MISSING, THREAD_WRONG, THREAD_SHORT -> SewingMachineMenu.THREAD;
			case PROTOTYPE_MISSING, PROTOTYPE_WRONG -> SewingMachineMenu.PROTOTYPE;
			case HEXBREW_MISSING, HEXBREW_WRONG -> SewingMachineMenu.HEXBREW;
			case NONE -> -1;
		};
		return index < 0 ? null : menu.slots.get(index);
	}

	private Component missingText(SewingMachineMenu.Missing missing) {
		return switch (missing) {
			case THREAD_MISSING -> GLLang.Sewing.THREAD_MISSING.get();
			case THREAD_WRONG -> GLLang.Sewing.THREAD_WRONG.get();
			case THREAD_SHORT -> GLLang.Sewing.THREAD_SHORT.get(menu.getThreadNeeded());
			case PROTOTYPE_MISSING -> GLLang.Sewing.PROTOTYPE_MISSING.get();
			case PROTOTYPE_WRONG -> GLLang.Sewing.PROTOTYPE_WRONG.get();
			case HEXBREW_MISSING -> GLLang.Sewing.HEXBREW_MISSING.get();
			case HEXBREW_WRONG -> GLLang.Sewing.HEXBREW_WRONG.get();
			case NONE -> Component.empty();
		};
	}

	@Override
	protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
		guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 4210752, false);
	}
}
