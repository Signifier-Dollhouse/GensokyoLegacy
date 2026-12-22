package dev.xkmc.gensokyolegacy.content.item.backpack;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackOpenStorage;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLMisc;
import dev.xkmc.l2core.base.menu.base.BaseContainerScreen;
import dev.xkmc.l2core.base.menu.base.MenuLayoutConfig;
import dev.xkmc.l2tabs.tabs.core.DelegateTabScreen;
import dev.xkmc.l2tabs.tabs.core.TabManager;
import dev.xkmc.l2tabs.tabs.core.TabToken;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Page screen: tabs, gadget fuel row, consumable lock editor and the fluid columns on open storage.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class BackpackScreen extends BaseContainerScreen<BackpackMenu> {

	private static final int LOCK_X = 8;
	private static final int LOCK_Y = 104;
	private static final int NEUTRAL = 0x80FFFFFF;
	private static final int VEIL = 0x80808080;
	private static final int HIGHLIGHT = 0x60FFFFFF;
	private static final int PANEL_BG = 0xFF8B8B8B;

	private boolean lockEditor = false;

	public BackpackScreen(BackpackMenu cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
	}

	@Override
	public void init() {
		super.init();
		if (menu.getKind() == BackpackKind.KAPPA) {
			TabManager<KappaTabData> manager = new TabManager<>(new DelegateTabScreen(this), new KappaTabData());
			manager.init(this::addRenderableWidget, kappaToken(menu.getPage()));
			return;
		}
		TabManager<BackpackTabData> manager = new TabManager<>(new DelegateTabScreen(this), new BackpackTabData());
		manager.init(this::addRenderableWidget, token(menu.getPage()));
	}

	private static TabToken<BackpackTabData, BackpackTab> token(BackpackPage page) {
		return switch (page) {
			case OPEN -> GLMisc.BACKPACK_TAB_OPEN.get();
			case SECURED -> GLMisc.BACKPACK_TAB_SECURED.get();
			case GADGET -> GLMisc.BACKPACK_TAB_GADGET.get();
			case CONSUMABLE -> GLMisc.BACKPACK_TAB_CONSUMABLE.get();
			case UPGRADE -> GLMisc.BACKPACK_TAB_UPGRADE.get();
		};
	}

	private static TabToken<KappaTabData, KappaTab> kappaToken(BackpackPage page) {
		return page == BackpackPage.UPGRADE ? GLMisc.KAPPA_TAB_UPGRADE.get() : GLMisc.KAPPA_TAB_OPEN.get();
	}

	public void switchPage(BackpackPage page) {
		if (menu.getPage() == page) return;
		click(BackpackMenu.PAGE_BUTTON + page.ordinal());
	}

	@Override
	protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
		getRenderer().start(g);
		if (menu.getPage() == BackpackPage.CONSUMABLE) drawLockButton(g);
		if (menu.getPage() == BackpackPage.GADGET) drawReservedSlots(g);
		if (menu.getPage() == BackpackPage.OPEN) drawTanks(g);
	}

	// The reserved row is not baked into the panel: a slot appears only while its dragonfly is in place.
	private void drawReservedSlots(GuiGraphics g) {
		MenuLayoutConfig.Rect rect = menu.getLayout().getComp("reserved");
		if (rect.w <= 0) return;
		var renderer = getRenderer();
		for (int i = 0; i < BackpackMenu.GADGET_SIZE; i++) {
			if (!menu.isSlotUnlocked(i)) continue;
			renderer.draw(g, "reserved", "slot", (i % rect.rx) * rect.w - 1, (i / rect.rx) * rect.h - 1);
		}
	}

	private void drawLockButton(GuiGraphics g) {
		MenuLayoutConfig.Rect rect = menu.getLayout().getSide("lock");
		if (rect.w <= 0) return;
		int x = leftPos + LOCK_X;
		int y = topPos + LOCK_Y;
		g.blit(MenuLayoutConfig.getTexture(BackpackPage.CONSUMABLE.sprite().id()),
				x, y, rect.x, rect.y, rect.w, rect.h);
		if (lockEditor) g.fill(x, y, x + rect.w, y + rect.h, HIGHLIGHT);
	}

	/**
	 * The rightmost columns of the open grid are one tank each: five rows of fluid rendering and a
	 * four-button configuration panel.
	 */
	private void drawTanks(GuiGraphics g) {
		MenuLayoutConfig.Rect open = menu.getLayout().getComp("open");
		MenuLayoutConfig.Rect fluid = menu.getLayout().getComp("fluid");
		MenuLayoutConfig.Rect conf = menu.getLayout().getComp("fluid_config");
		int count = menu.tankCount();
		for (int i = 0; i < count; i++) {
			int col = BackpackOpenStorage.COLUMNS - count + i;
			int x = leftPos + open.x + col * open.w;
			g.fill(x, topPos + open.y, x + open.w, topPos + conf.y + conf.h, PANEL_BG);
			drawFluid(g, i, x, topPos + fluid.y, fluid.h * fluid.ry);
			drawConfig(g, i, x, topPos + conf.y);
		}
	}

	private int hoveredTank(double mx, double my) {
		if (menu.getPage() != BackpackPage.OPEN) return -1;
		MenuLayoutConfig.Rect fluid = menu.getLayout().getComp("fluid");
		int count = menu.tankCount();
		for (int i = 0; i < count; i++) {
			int col = BackpackOpenStorage.COLUMNS - count + i;
			int x = fluid.x + col * fluid.w;
			if (isHovering(x, fluid.y, fluid.w, fluid.h * fluid.ry, mx, my)) return i;
		}
		return -1;
	}

	private void drawFluid(GuiGraphics g, int index, int x, int y, int height) {
		FluidStack fluid = menu.getClientTank(index);
		if (fluid.isEmpty()) return;
		int cap = menu.getTankCapacity(index);
		if (cap <= 0) return;
		int fill = Math.max(1, Math.round((height - 2) * Math.min(cap, fluid.getAmount()) / cap));
		TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
				.apply(IClientFluidTypeExtensions.of(fluid.getFluid()).getStillTexture(fluid));
		int color = IClientFluidTypeExtensions.of(fluid.getFluid()).getTintColor(fluid);
		g.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1f);
		g.blit(x + 1, y + height - 1 - fill, 0, 16, fill, sprite);
		g.setColor(1f, 1f, 1f, 1f);
	}

	private void drawConfig(GuiGraphics g, int index, int x, int y) {
		String[] labels = {"x", "L", "<", ">"};
		for (int i = 0; i < labels.length; i++) {
			int bx = x + (i % 2) * 9;
			int by = y + (i / 2) * 9;
			int color = 0xAAAAAA;
			if (i == 1 && menu.isTankLocked(index)) color = 0x55FF55;
			g.fill(bx, by, bx + 9, by + 9, 0x303030);
			g.drawString(font, labels[i], bx + 3, by, color, false);
		}
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 4210752, false);
		switch (menu.getPage()) {
			case CONSUMABLE -> drawSectionLabel(g, BackpackSection.CONSUMABLE, GLLang.Backpack.SECTION_CONSUMABLE.get());
			case OPEN -> drawSectionLabel(g, BackpackSection.OPEN, menu.getKind().openLabel());
			case SECURED -> drawSectionLabel(g, BackpackSection.SECURED, GLLang.Backpack.PAGE_SECURED.get());
			case GADGET -> {
				drawSectionLabel(g, BackpackSection.UPGRADE, GLLang.Backpack.PAGE_GADGET.get());
				g.drawString(font, GLLang.Backpack.GADGET_HINT.get(), 8, 70, 4210752, false);
			}
			case UPGRADE -> {
				drawSectionLabel(g, BackpackSection.UPGRADE, GLLang.Backpack.PAGE_UPGRADE.get());
				g.drawString(font, GLLang.Backpack.UPGRADE_HINT.get(), 8, 70, 4210752, false);
			}
		}
	}

	private void drawSectionLabel(GuiGraphics g, BackpackSection section, Component text) {
		MenuLayoutConfig.Rect rect = menu.getLayout().getComp(menu.getPage().comp(section));
		g.drawString(font, text, rect.x, rect.y - 10, 4210752, false);
	}

	@Override
	protected void renderSlot(GuiGraphics g, Slot slot) {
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
				MenuLayoutConfig.Rect frame = menu.getLayout().getSide("lock_frame");
				g.blit(MenuLayoutConfig.getTexture(BackpackPage.CONSUMABLE.sprite().id()),
						x, y, frame.x, frame.y, frame.w, frame.h);
			}
		}
		super.renderSlot(g, slot);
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

	/**
	 * Returns the menu button id for the hovered 9x9 config button, or -1.
	 */
	private int hoveredConfig(double mx, double my) {
		if (menu.getPage() != BackpackPage.OPEN) return -1;
		MenuLayoutConfig.Rect conf = menu.getLayout().getComp("fluid_config");
		int count = menu.tankCount();
		for (int i = 0; i < count; i++) {
			int col = BackpackOpenStorage.COLUMNS - count + i;
			int bx = conf.x + col * conf.w - 1;
			int by = conf.y - 1;
			for (int b = 0; b < BackpackMenu.TANK_ACTIONS; b++) {
				int x = bx + (b % 2) * 9;
				int y = by + (b / 2) * 9;
				if (isHovering(x, y, 9, 9, mx, my)) return BackpackMenu.TANK_CONFIG + i * BackpackMenu.TANK_ACTIONS + b;
			}
		}
		return -1;
	}

	private boolean isLocked(int index) {
		return !menu.getSlot(BackpackMenu.MIRROR_START + index).getItem().isEmpty();
	}

	private boolean hoveringLockButton(double mx, double my) {
		MenuLayoutConfig.Rect rect = menu.getLayout().getSide("lock");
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
			int config = hoveredConfig(mx, my);
			if (config >= 0) {
				click(config);
				return true;
			}
			int tank = hoveredTank(mx, my);
			if (tank >= 0) {
				click(BackpackMenu.TANK_CLICK + tank);
				return true;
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
		int config = hoveredConfig(mx, my);
		if (config >= 0) {
			int action = (config - BackpackMenu.TANK_CONFIG) % BackpackMenu.TANK_ACTIONS;
			Component key = switch (action) {
				case 0 -> GLLang.Backpack.FLUID_DELETE.get();
				case 1 -> GLLang.Backpack.FLUID_LOCK.get();
				case 2 -> GLLang.Backpack.FLUID_MOVE_LEFT.get();
				default -> GLLang.Backpack.FLUID_MOVE_RIGHT.get();
			};
			g.renderTooltip(font, key, mx, my);
			return;
		}
		super.renderTooltip(g, mx, my);
	}

}
