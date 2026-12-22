package dev.xkmc.gensokyolegacy.content.entity.dolls.menu;

import dev.xkmc.gensokyolegacy.content.entity.dolls.DollEntity;
import dev.xkmc.gensokyolegacy.content.ui.util.EntityPreviewRenderer;
import dev.xkmc.l2library.base.menu.base.BaseContainerScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class DollLoadoutScreen extends BaseContainerScreen<DollLoadoutMenu> {

	public DollLoadoutScreen(DollLoadoutMenu cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
		this.imageWidth = 192;
	}

	@Override
	protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
		var sr = menu.sprite.get().getRenderer(this);
		sr.start(g);
		if (menu.getLoadoutSlot("main").getItem().isEmpty())
			sr.draw(g, "main", "slotbg_main", 0, 0);
		if (menu.getLoadoutSlot("off").getItem().isEmpty())
			sr.draw(g, "off", "slotbg_off", 0, 0);
		if (menu.getLoadoutSlot("core").getItem().isEmpty())
			sr.draw(g, "core", "slotbg_core", 0, 0);
		if (menu.getLoadoutSlot("cloth").getItem().isEmpty())
			sr.draw(g, "cloth", "slotbg_cloth", 0, 0);
		renderPreview(g, mx, my);
	}

	private void renderPreview(GuiGraphics g, int mx, int my) {
		DollEntity doll = menu.getDoll();
		if (doll == null) return;
		int x = leftPos + 95;
		int y = topPos + 34;
		double lx = x - mx;
		double ly = y - my;
		float ax = (float) Math.atan(lx / 50.0);
		float ay = (float) Math.atan(ly / 50.0);
		EntityPreviewRenderer.renderEntityInInventoryFollowsAngle(g,
				leftPos + 68, topPos + 11, leftPos + 122, topPos + 57,
				40, 0.0625f, ax, ay, doll);
	}

	@Override
	protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
		guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 4210752, false);
	}

}
