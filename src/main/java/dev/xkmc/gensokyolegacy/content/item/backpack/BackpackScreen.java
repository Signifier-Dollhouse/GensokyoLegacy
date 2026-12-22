package dev.xkmc.gensokyolegacy.content.item.backpack;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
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
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Page screen: tabs, gadget fuel row, open-storage lock/delete modes and the fluid columns.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class BackpackScreen extends BaseContainerScreen<BackpackMenu> {

	private static final int TOGGLE_Y = 4;
	private static final int TOGGLE_RIGHT = 170;
	private static final int TOGGLE_GAP = 2;
	private static final int TOGGLE_SIZE = 9;
	private static final int DELETE_X = TOGGLE_RIGHT - TOGGLE_SIZE;
	private static final int LOCK_X = DELETE_X - TOGGLE_SIZE - TOGGLE_GAP;
	private static final int CONFIG_ROW_Y = 9;
	private static final int VEIL = 0x80808080;
	private static final int HIGHLIGHT = 0x60FFFFFF;

	private enum ToggleMode { NONE, LOCK, DELETE }

	private ToggleMode mode = ToggleMode.NONE;

	public BackpackScreen(BackpackMenu cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
	}

	@Override
	public void init() {
		super.init();
		if (menu.getKind() == BackpackKind.KAPPA) return;
		TabManager<BackpackTabData> manager = new TabManager<>(new DelegateTabScreen(this), new BackpackTabData());
		manager.init(this::addRenderableWidget, token(menu.getPage()));
	}

	private static TabToken<BackpackTabData, BackpackTab> token(BackpackPage page) {
		return switch (page) {
			case OPEN -> GLMisc.BACKPACK_TAB_OPEN.get();
			case SECURED -> GLMisc.BACKPACK_TAB_SECURED.get();
			case GADGET -> GLMisc.BACKPACK_TAB_GADGET.get();
		};
	}

	public void switchPage(BackpackPage page) {
		if (menu.getPage() == page) return;
		click(BackpackMenu.PAGE_BUTTON + page.ordinal());
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partial) {
		super.render(g, mx, my, partial);
		if (menu.getPage() == BackpackPage.OPEN && mode != ToggleMode.NONE) {
			ResourceLocation texture = MenuLayoutConfig.getTexture(BackpackPage.OPEN.sprite().id());
			String sprite = mode == ToggleMode.LOCK ? "lock_icon" : "delete_icon";
			MenuLayoutConfig.Rect rect = menu.getLayout().getSide(sprite);
			drawIcon(g, texture, rect, mx - rect.w / 2, my - rect.h / 2);
		}
	}

	@Override
	protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
		getRenderer().start(g);
		if (menu.getPage() == BackpackPage.GADGET) drawReservedSlots(g);
		if (menu.getPage() == BackpackPage.OPEN) {
			drawDollSlots(g);
			drawTanks(g);
			drawToggles(g);
		}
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

	private void drawToggles(GuiGraphics g) {
		ResourceLocation texture = MenuLayoutConfig.getTexture(BackpackPage.OPEN.sprite().id());
		drawToggle(g, texture, "lock_icon", LOCK_X, mode == ToggleMode.LOCK);
		drawToggle(g, texture, "delete_icon", DELETE_X, mode == ToggleMode.DELETE);
	}

	private void drawToggle(GuiGraphics g, ResourceLocation texture, String sprite, int x, boolean active) {
		MenuLayoutConfig.Rect rect = menu.getLayout().getSide(sprite);
		if (rect.w <= 0) return;
		int sx = leftPos + x;
		int sy = topPos + TOGGLE_Y;
		drawIcon(g, texture, rect, sx, sy);
		if (active) g.fill(sx, sy, sx + rect.w, sy + rect.h, HIGHLIGHT);
	}

	private static void drawIcon(GuiGraphics g, ResourceLocation texture, MenuLayoutConfig.Rect rect, int x, int y) {
		if (rect.w <= 0) return;
		g.blit(texture, x, y, rect.x, rect.y, rect.w, rect.h);
	}

	// The doll slots only appear while their upgrade is installed; the grid cells underneath stay open otherwise.
	private void drawDollSlots(GuiGraphics g) {
		if (!menu.hasDollUpgrade()) return;
		MenuLayoutConfig.Rect rect = menu.getLayout().getComp("doll");
		if (rect.w <= 0) return;
		var renderer = getRenderer();
		for (int row = 0; row < rect.ry; row++)
			for (int col = 0; col < rect.rx; col++)
				renderer.draw(g, "doll", "doll_slot", col * rect.w - 1, row * rect.h - 1);
	}

	/**
	 * The rightmost columns of the open grid are one tank each: five rows of fluid rendering and a
	 * two-button swap panel.
	 */
	private void drawTanks(GuiGraphics g) {
		MenuLayoutConfig.Rect open = menu.getLayout().getComp("open");
		MenuLayoutConfig.Rect fluid = menu.getLayout().getComp("fluid");
		MenuLayoutConfig.Rect conf = menu.getLayout().getComp("fluid_config");
		MenuLayoutConfig.Rect slot = menu.getLayout().getSide("slot");
		ResourceLocation texture = MenuLayoutConfig.getTexture(BackpackPage.OPEN.sprite().id());
		int count = menu.tankCount();
		int height = fluid.h * fluid.ry;
		for (int i = 0; i < count; i++) {
			int col = BackpackOpenStorage.COLUMNS - count + i;
			int x = leftPos + open.x + col * open.w - 1;
			int y = topPos + fluid.y - 1;
			drawElongatedSlot(g, texture, slot, x, y, height);
			drawFluid(g, i, x, y, height);
			if (menu.isTankLocked(i)) drawTankLock(g, texture, slot, x, y);
			drawConfig(g, i, x, topPos + conf.y - 1);
		}
	}

	private void drawTankLock(GuiGraphics g, ResourceLocation texture, MenuLayoutConfig.Rect slot, int x, int y) {
		MenuLayoutConfig.Rect icon = menu.getLayout().getSide("lock_icon");
		drawIcon(g, texture, icon, x + (slot.w - icon.w) / 2, y + (slot.w - icon.h) / 2);
	}

	// Repeat the flat middle rows of the side slot sprite so the tank frame spans the fluid rows.
	private void drawElongatedSlot(GuiGraphics g, ResourceLocation texture, MenuLayoutConfig.Rect slot,
								   int x, int y, int height) {
		g.blit(texture, x, y, slot.x, slot.y, slot.w, 1);
		int mid = height - 2;
		for (int done = 0; done < mid; ) {
			int h = Math.min(slot.h - 2, mid - done);
			g.blit(texture, x, y + 1 + done, slot.x, slot.y + 1, slot.w, h);
			done += h;
		}
		g.blit(texture, x, y + height - 1, slot.x, slot.y + slot.h - 1, slot.w, 1);
	}

	private int hoveredTank(double mx, double my) {
		if (menu.getPage() != BackpackPage.OPEN) return -1;
		MenuLayoutConfig.Rect fluid = menu.getLayout().getComp("fluid");
		int count = menu.tankCount();
		for (int i = 0; i < count; i++) {
			int col = BackpackOpenStorage.COLUMNS - count + i;
			int x = fluid.x + col * fluid.w - 1;
			if (isHovering(x, fluid.y - 1, fluid.w, fluid.h * fluid.ry, mx, my)) return i;
		}
		return -1;
	}

	private void drawFluid(GuiGraphics g, int index, int x, int y, int height) {
		FluidStack fluid = menu.getClientTank(index);
		if (fluid.isEmpty()) return;
		int cap = menu.getTankCapacity(index);
		if (cap <= 0) return;
		int fill = Math.max(1, Math.round((height - 2) * Math.min(cap, fluid.getAmount()) / cap));
		IClientFluidTypeExtensions fluidType = IClientFluidTypeExtensions.of(fluid.getFluid());
		TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
				.apply(fluidType.getStillTexture(fluid));
		int color = fluidType.getTintColor(fluid);
		float red = (color >> 16 & 255) / 255f;
		float green = (color >> 8 & 255) / 255f;
		float blue = (color & 255) / 255f;
		RenderSystem.setShaderTexture(0, sprite.atlasLocation());
		RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		var matrix = g.pose().last().pose();
		var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		int left = x + 1;
		int right = left + 16;
		int bottom = y + height - 1;
		for (int drawn = 0; drawn < fill; ) {
			int tile = Math.min(16, fill - drawn);
			int top = bottom - drawn - tile;
			float v0 = sprite.getV((16 - tile) / 16f);
			float v1 = sprite.getV(1f);
			buffer.addVertex(matrix, left, top, 0).setUv(sprite.getU0(), v0).setColor(red, green, blue, 1f);
			buffer.addVertex(matrix, left, top + tile, 0).setUv(sprite.getU0(), v1).setColor(red, green, blue, 1f);
			buffer.addVertex(matrix, right, top + tile, 0).setUv(sprite.getU1(), v1).setColor(red, green, blue, 1f);
			buffer.addVertex(matrix, right, top, 0).setUv(sprite.getU1(), v0).setColor(red, green, blue, 1f);
			drawn += tile;
		}
		BufferUploader.drawWithShader(buffer.buildOrThrow());
	}

	private void drawConfig(GuiGraphics g, int index, int x, int y) {
		String[] labels = {"<", ">"};
		for (int i = 0; i < labels.length; i++) {
			int bx = x + i * 9;
			int by = y + CONFIG_ROW_Y;
			g.fill(bx, by, bx + 9, by + 9, 0x303030);
			g.drawString(font, labels[i], bx + 3, by, 0xAAAAAA, false);
		}
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 4210752, false);
		switch (menu.getPage()) {
			case OPEN -> drawSectionLabel(g, BackpackSection.OPEN, menu.getKind().openLabel());
			case SECURED -> drawSectionLabel(g, BackpackSection.SECURED, GLLang.Backpack.PAGE_SECURED.get());
			case GADGET -> {
				drawSectionLabel(g, BackpackSection.UPGRADE, GLLang.Backpack.PAGE_GADGET.get());
				g.drawString(font, GLLang.Backpack.GADGET_HINT.get(), 8, 70, 4210752, false);
			}
		}
	}

	private void drawSectionLabel(GuiGraphics g, BackpackSection section, Component text) {
		MenuLayoutConfig.Rect rect = menu.getLayout().getComp(menu.getPage().comp(section));
		g.drawString(font, text, rect.x, rect.y - 10, 4210752, false);
	}

	@Override
	protected void renderSlot(GuiGraphics g, Slot slot) {
		int index = openIndex(slot);
		if (index >= 0 && slot.isActive()) {
			ItemStack lock = menu.getSlot(BackpackMenu.OPEN_MIRROR_START + index).getItem();
			if (!lock.isEmpty()) {
				int x = slot.x - 1;
				int y = slot.y - 1;
				if (slot.getItem().isEmpty()) {
					g.renderFakeItem(lock, slot.x, slot.y);
					g.fillGradient(RenderType.guiOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16,
							VEIL, VEIL, 0);
				}
				MenuLayoutConfig.Rect frame = menu.getLayout().getSide("lock_frame");
				g.blit(MenuLayoutConfig.getTexture(BackpackPage.OPEN.sprite().id()),
						x, y, frame.x, frame.y, frame.w, frame.h);
			}
		}
		super.renderSlot(g, slot);
	}

	private int openIndex(Slot slot) {
		if (menu.getPage() != BackpackPage.OPEN) return -1;
		if (slot.index < BackpackMenu.OPEN_STORAGE_START || slot.index >= BackpackMenu.OPEN_DOLL_START) return -1;
		return slot.index - BackpackMenu.OPEN_STORAGE_START;
	}

	private int hoveredOpenSlot(double mx, double my) {
		if (menu.getPage() != BackpackPage.OPEN) return -1;
		for (int i = 0; i < BackpackMenu.OPEN_SIZE; i++) {
			Slot slot = menu.getSlot(BackpackMenu.OPEN_STORAGE_START + i);
			if (!slot.isActive()) continue;
			if (isHovering(slot.x, slot.y, 16, 16, mx, my)) return i;
		}
		return -1;
	}

	private boolean hoveredEmptyUpgrade(double mx, double my) {
		if (menu.getPage() != BackpackPage.OPEN) return false;
		for (int i = 0; i < BackpackMenu.UPGRADE_SIZE; i++) {
			Slot slot = menu.getSlot(BackpackMenu.CONTENT_START + i);
			if (slot.getItem().isEmpty() && isHovering(slot.x, slot.y, 16, 16, mx, my)) return true;
		}
		return false;
	}

	private boolean hoveredEmptyDoll(double mx, double my) {
		if (menu.getPage() != BackpackPage.OPEN || !menu.hasDollUpgrade()) return false;
		for (int i = 0; i < BackpackMenu.DOLL_SIZE; i++) {
			Slot slot = menu.getSlot(BackpackMenu.OPEN_DOLL_START + i);
			if (slot.getItem().isEmpty() && isHovering(slot.x, slot.y, 16, 16, mx, my)) return true;
		}
		return false;
	}

	/**
	 * Returns the menu button id for the hovered 9x9 swap button, or -1.
	 */
	private int hoveredConfig(double mx, double my) {
		if (menu.getPage() != BackpackPage.OPEN) return -1;
		MenuLayoutConfig.Rect conf = menu.getLayout().getComp("fluid_config");
		int count = menu.tankCount();
		for (int i = 0; i < count; i++) {
			int col = BackpackOpenStorage.COLUMNS - count + i;
			int bx = conf.x + col * conf.w - 1;
			int by = conf.y - 1 + CONFIG_ROW_Y;
			for (int b = 0; b < BackpackMenu.TANK_ACTIONS; b++) {
				int x = bx + b * 9;
				if (isHovering(x, by, 9, 9, mx, my)) return BackpackMenu.TANK_CONFIG + i * BackpackMenu.TANK_ACTIONS + b;
			}
		}
		return -1;
	}

	private boolean isLocked(int index) {
		return !menu.getSlot(BackpackMenu.OPEN_MIRROR_START + index).getItem().isEmpty();
	}

	private boolean hoveringLockToggle(double mx, double my) {
		return menu.getPage() == BackpackPage.OPEN && isHovering(LOCK_X, TOGGLE_Y, TOGGLE_SIZE, TOGGLE_SIZE, mx, my);
	}

	private boolean hoveringDeleteToggle(double mx, double my) {
		return menu.getPage() == BackpackPage.OPEN && isHovering(DELETE_X, TOGGLE_Y, TOGGLE_SIZE, TOGGLE_SIZE, mx, my);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 || button == 1) {
			if (hoveringLockToggle(mx, my)) {
				mode = mode == ToggleMode.LOCK ? ToggleMode.NONE : ToggleMode.LOCK;
				return true;
			}
			if (hoveringDeleteToggle(mx, my)) {
				mode = mode == ToggleMode.DELETE ? ToggleMode.NONE : ToggleMode.DELETE;
				return true;
			}
			if (menu.getPage() == BackpackPage.OPEN) {
				int config = hoveredConfig(mx, my);
				if (config >= 0) {
					click(config);
					return true;
				}
				int tank = hoveredTank(mx, my);
				if (tank >= 0) {
					if (mode == ToggleMode.LOCK) {
						click(BackpackMenu.TANK_MODE + tank * BackpackMenu.TANK_MODE_ACTIONS + BackpackMenu.LOCK_ACTION);
					} else if (mode == ToggleMode.DELETE) {
						click(BackpackMenu.TANK_MODE + tank * BackpackMenu.TANK_MODE_ACTIONS + BackpackMenu.DELETE_ACTION);
					} else {
						click(BackpackMenu.TANK_CLICK + tank);
					}
					return true;
				}
				int open = hoveredOpenSlot(mx, my);
				if (open >= 0 && mode != ToggleMode.NONE) {
					if (mode == ToggleMode.LOCK) {
						if (isLocked(open) || !menu.getSlot(BackpackMenu.OPEN_STORAGE_START + open).getItem().isEmpty()) {
							click(BackpackMenu.OPEN_CONFIG + open * BackpackMenu.OPEN_ACTIONS + BackpackMenu.LOCK_ACTION);
						}
					} else if (!menu.getSlot(BackpackMenu.OPEN_STORAGE_START + open).getItem().isEmpty()) {
						click(BackpackMenu.OPEN_CONFIG + open * BackpackMenu.OPEN_ACTIONS + BackpackMenu.DELETE_ACTION);
					}
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	protected void renderTooltip(GuiGraphics g, int mx, int my) {
		if (hoveringLockToggle(mx, my)) {
			g.renderTooltip(font, GLLang.Backpack.LOCK_MODE.get(), mx, my);
			return;
		}
		if (hoveringDeleteToggle(mx, my)) {
			g.renderTooltip(font, GLLang.Backpack.DELETE_MODE.get(), mx, my);
			return;
		}
		if (menu.getPage() == BackpackPage.OPEN) {
			int open = hoveredOpenSlot(mx, my);
			if (open >= 0) {
				if (mode == ToggleMode.LOCK) {
					Component key = isLocked(open) ? GLLang.Backpack.UNLOCK.get() : GLLang.Backpack.LOCK.get();
					g.renderTooltip(font, key, mx, my);
					return;
				}
				ItemStack lock = menu.getSlot(BackpackMenu.OPEN_MIRROR_START + open).getItem();
				if (!lock.isEmpty()) {
					ItemStack hovered = menu.getSlot(BackpackMenu.OPEN_STORAGE_START + open).getItem();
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
				Component key = action == 0
						? GLLang.Backpack.FLUID_MOVE_LEFT.get() : GLLang.Backpack.FLUID_MOVE_RIGHT.get();
				g.renderTooltip(font, key, mx, my);
				return;
			}
			int tank = hoveredTank(mx, my);
			if (tank >= 0) {
				FluidStack fluid = menu.getClientTank(tank);
				List<Component> list = new ArrayList<>();
				if (fluid.isEmpty()) {
					list.add(GLLang.Backpack.TANK_EMPTY.get());
					list.add(GLLang.Backpack.TANK_AMOUNT.get(0, menu.getTankCapacity(tank)));
				} else {
					list.add(fluid.getHoverName());
					list.add(GLLang.Backpack.TANK_AMOUNT.get(fluid.getAmount(), menu.getTankCapacity(tank)));
				}
				FluidStack lock = menu.getClientTankLock(tank);
				if (!lock.isEmpty()) list.add(GLLang.Backpack.LOCKED.get(lock.getHoverName()));
				if (fluid.isEmpty()) list.add(GLLang.Backpack.TANK_HINT.get());
				g.renderComponentTooltip(font, list, mx, my);
				return;
			}
		}
		if (hoveredEmptyUpgrade(mx, my)) {
			g.renderTooltip(font, GLLang.Backpack.UPGRADE_SLOT.get(), mx, my);
			return;
		}
		if (hoveredEmptyDoll(mx, my)) {
			g.renderTooltip(font, GLLang.Backpack.DOLL_SLOT.get(), mx, my);
			return;
		}
		super.renderTooltip(g, mx, my);
	}

}
