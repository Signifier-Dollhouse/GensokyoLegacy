package dev.xkmc.gensokyolegacy.mixin.cosmetic;

import dev.xkmc.gensokyolegacy.content.item.common.SlotOverlayScreen;
import dev.xkmc.gensokyolegacy.content.ui.trade.TradeScreen;
import dev.xkmc.gensokyolegacy.content.ui.trade.TradeSlot;
import dev.xkmc.gensokyolegacy.event.GLClientEventHandlers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public class AbstractContainerScreenMixin {

	/**
	 * {@code renderSlot} is private in 1.20.1, so screens with custom slot drawing hook in here.
	 */
	@Inject(method = "renderSlot", at = @At("HEAD"), cancellable = true)
	public void gensokyolegacy$renderSlotBefore(GuiGraphics g, Slot slot, CallbackInfo ci) {
		if (slot instanceof TradeSlot && Minecraft.getInstance().screen instanceof TradeScreen screen) {
			screen.renderTradeSlot(g, slot);
			ci.cancel();
		} else if (Minecraft.getInstance().screen instanceof SlotOverlayScreen screen
				&& screen.renderSlotBefore(g, slot)) {
			ci.cancel();
		}
	}

	@Inject(method = "renderSlot", at = @At("TAIL"))
	public void gensokyolegacy$renderSlotContent(GuiGraphics g, Slot slot, CallbackInfo ci) {
		GLClientEventHandlers.onSlotRender(g, slot.getItem(), slot);
		if (Minecraft.getInstance().screen instanceof SlotOverlayScreen screen) {
			screen.renderSlotAfter(g, slot);
		}
	}

}
