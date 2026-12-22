package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.content.item.common.SlotOverlayScreen;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLMisc;
import dev.xkmc.l2library.base.menu.base.BaseContainerScreen;
import dev.xkmc.l2library.base.menu.base.MenuLayoutConfig;
import dev.xkmc.gensokyolegacy.compat.tabs.DelegateTabScreen;
import dev.xkmc.gensokyolegacy.compat.tabs.TabManager;
import dev.xkmc.gensokyolegacy.compat.tabs.TabToken;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Page screen: tab strip, consumable lock editor, and the lock veil/border pass.
 *
 * @see "doc/design/item/nitori_backpack.md"
 */
public class BackpackScreen extends BaseContainerScreen<BackpackMenu> implements SlotOverlayScreen {

	private static final int LOCK_X = 8;
	private static final int LOCK_Y = 104;
	private static final int NEUTRAL = 0x80FFFFFF;
	private static final int VEIL = 0x80808080;
	private static final int HIGHLIGHT = 0x60FFFFFF;

	private boolean lockEditor = false;
	private @Nullable TabManager<BackpackTabData> tabs;

	public BackpackScreen(BackpackMenu cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
	}

	@Override
	public void init() {
		super.init();
		if (!menu.getKind().tabbed()) {
			tabs = null;
			return;
		}
		tabs = new TabManager<>(new DelegateTabScreen(this), new BackpackTabData());
		tabs.init(this::addRenderableWidget, token(menu.getPage()));
	}

	private static TabToken<BackpackTabData, BackpackTab> token(BackpackPage page) {
		return switch (page) {
			case OPEN -> GLMisc.BACKPACK_TAB_OPEN;
			case SECURED -> GLMisc.BACKPACK_TAB_SECURED;
			case UPGRADE -> GLMisc.BACKPACK_TAB_UPGRADE;
			case CONSUMABLE -> GLMisc.BACKPACK_TAB_CONSUMABLE;
		};
	}

	public void switchPage(BackpackPage page) {
		if (menu.getPage() == page) return;
		click(BackpackMenu.PAGE_BUTTON + page.ordinal());
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partial) {
		super.render(g, mx, my, partial);
		if (tabs != null) tabs.onToolTipRender(g, mx, my);
	}

	@Override
	protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
		MenuLayoutConfig layout = menu.getPage().sprite().get();
		renderBackground(g);
		if (tabs != null) tabs.renderUnselected(g);
		g.blit(layout.getTexture(), leftPos, topPos, 0, 0, imageWidth, imageHeight);
		if (menu.getPage() == BackpackPage.CONSUMABLE) drawLockButton(g);
		if (menu.getPage() == BackpackPage.UPGRADE) drawReservedSlots(g);
	}

	// The reserved row is not baked into the panel: a slot appears only while its dragonfly is in place.
	private void drawReservedSlots(GuiGraphics g) {
		MenuLayoutConfig.Rect rect = menu.getPage().sprite().get().getComp("reserved");
		if (rect.w <= 0) return;
		var renderer = menu.getPage().sprite().get().getRenderer(this);
		for (int i = 0; i < BackpackMenu.UPGRADE_SIZE; i++) {
			if (!menu.isSlotUnlocked(i)) continue;
			renderer.draw(g, "reserved", "slot", (i % rect.rx) * rect.w - 1, (i / rect.rx) * rect.h - 1);
		}
	}

	private void drawLockButton(GuiGraphics g) {
		MenuLayoutConfig.Rect rect = menu.getPage().sprite().get().getSide("lock");
		if (rect.w <= 0) return;
		int x = leftPos + LOCK_X;
		int y = topPos + LOCK_Y;
		g.blit(menu.getPage().sprite().get().getTexture(),
				x, y, rect.x, rect.y, rect.w, rect.h);
		if (lockEditor) g.fill(x, y, x + rect.w, y + rect.h, HIGHLIGHT);
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 4210752, false);
		switch (menu.getPage()) {
			case CONSUMABLE -> {
				drawSectionLabel(g, BackpackSection.DOLL, GLLang.Backpack.SECTION_DOLL.get());
				drawSectionLabel(g, BackpackSection.CONSUMABLE, GLLang.Backpack.SECTION_CONSUMABLE.get());
			}
			case OPEN -> drawSectionLabel(g, BackpackSection.OPEN, menu.getKind().openLabel());
			case SECURED -> drawSectionLabel(g, BackpackSection.SECURED, GLLang.Backpack.PAGE_SECURED.get());
			case UPGRADE -> {
				drawSectionLabel(g, BackpackSection.UPGRADE, GLLang.Backpack.PAGE_UPGRADE.get());
				g.drawString(font, GLLang.Backpack.UPGRADE_HINT.get(), 8, 70, 4210752, false);
			}
		}
	}

	private void drawSectionLabel(GuiGraphics g, BackpackSection section, Component text) {
		MenuLayoutConfig.Rect rect = menu.getPage().sprite().get().getComp(menu.getPage().comp(section));
		g.drawString(font, text, rect.x, rect.y - 10, 4210752, false);
	}

	@Override
	public boolean renderSlotBefore(GuiGraphics g, Slot slot) {
		int index = consumableIndex(slot);
		if (index >= 0) {
			int x = slot.x - 1;
			int y = slot.y - 1;
			ItemStack lock = menu.getSlot(BackpackMenu.MIRROR_START + index).getItem();
			if (lockEditor) border(g, x, y, 18, 18, NEUTRAL);
			if (!lock.isEmpty()) {
				if (slot.getItem().isEmpty()) {
					g.renderFakeItem(lock, slot.x, slot.y);
					g.fillGradient(RenderType.guiOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16,
							VEIL, VEIL, 0);
				}
				MenuLayoutConfig.Rect frame = menu.getPage().sprite().get().getSide("lock_frame");
				g.blit(menu.getPage().sprite().get().getTexture(),
						x, y, frame.x, frame.y, frame.w, frame.h);
			}
		}
		return false;
	}

	private static void border(GuiGraphics g, int x, int y, int w, int h, int color) {
		g.fill(x, y, x + w, y + 1, color);
		g.fill(x, y + h - 1, x + w, y + h, color);
		g.fill(x, y, x + 1, y + h, color);
		g.fill(x + w - 1, y, x + w, y + h, color);
	}

	private int consumableIndex(Slot slot) {
		if (menu.getPage() != BackpackPage.CONSUMABLE) return -1;
		if (slot.index < BackpackMenu.CONSUMABLE_START || slot.index >= BackpackMenu.MIRROR_START) return -1;
		return slot.index - BackpackMenu.CONSUMABLE_START;
	}

	private int hoveredConsumable(double mx, double my) {
		if (menu.getPage() != BackpackPage.CONSUMABLE) return -1;
		for (int i = 0; i < BackpackMenu.CONSUMABLE_SIZE; i++) {
			Slot slot = menu.getSlot(BackpackMenu.CONSUMABLE_START + i);
			if (isHovering(slot.x, slot.y, 16, 16, mx, my)) return i;
		}
		return -1;
	}

	private boolean isLocked(int index) {
		return !menu.getSlot(BackpackMenu.MIRROR_START + index).getItem().isEmpty();
	}

	private boolean hoveringLockButton(double mx, double my) {
		MenuLayoutConfig.Rect rect = menu.getPage().sprite().get().getSide("lock");
		return rect.w > 0 && isHovering(LOCK_X, LOCK_Y, rect.w, rect.h, mx, my);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 || button == 1) {
			if (menu.getPage() == BackpackPage.CONSUMABLE && hoveringLockButton(mx, my)) {
				lockEditor = !lockEditor;
				return true;
			}
			if (lockEditor) {
				int index = hoveredConsumable(mx, my);
				if (index >= 0) {
					if (isLocked(index) || !menu.getSlot(BackpackMenu.CONSUMABLE_START + index).getItem().isEmpty()) {
						click(index);
					}
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	protected void renderTooltip(GuiGraphics g, int mx, int my) {
		int index = hoveredConsumable(mx, my);
		if (index >= 0) {
			if (lockEditor) {
				Component key = isLocked(index) ? GLLang.Backpack.UNLOCK.get() : GLLang.Backpack.LOCK.get();
				g.renderTooltip(font, key, mx, my);
				return;
			}
			ItemStack lock = menu.getSlot(BackpackMenu.MIRROR_START + index).getItem();
			if (!lock.isEmpty()) {
				ItemStack hovered = menu.getSlot(BackpackMenu.CONSUMABLE_START + index).getItem();
				List<Component> list = new ArrayList<>();
				if (!hovered.isEmpty()) list.addAll(getTooltipFromContainerItem(hovered));
				list.add(GLLang.Backpack.LOCKED.get(lock.getHoverName()));
				g.renderComponentTooltip(font, list, mx, my);
				return;
			}
		}
		super.renderTooltip(g, mx, my);
	}

}
