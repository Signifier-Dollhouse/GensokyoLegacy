package dev.xkmc.gensokyolegacy.content.item.common;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

/**
 * Lets a container screen draw slot overlays around vanilla's private {@code renderSlot}.
 */
public interface SlotOverlayScreen {

	/**
	 * Called before vanilla draws the slot; return true to skip the vanilla pass.
	 */
	default boolean renderSlotBefore(GuiGraphics g, Slot slot) {
		return false;
	}

	/**
	 * Called after vanilla draws the slot, unless the before pass cancelled it.
	 */
	default void renderSlotAfter(GuiGraphics g, Slot slot) {
	}

}
