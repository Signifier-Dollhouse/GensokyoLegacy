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

	private boolean lockEditor = false;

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
			case CONSUMABLE -> GLMisc.BACKPACK_TAB_CONSUMABLE.get();
		};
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
		if (menu.getPage() == BackpackPage.OPEN) {
			drawDollSlots(g);
			drawTanks(g);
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

	private void drawLockButton(GuiGraphics g) {
		MenuLayoutConfig.Rect rect = menu.getLayout().getSide("lock");
		if (rect.w <= 0) return;
		int x = leftPos + LOCK_X;
		int y = topPos + LOCK_Y;
		g.blit(MenuLayoutConfig.getTexture(BackpackPage.CONSUMABLE.sprite().id()),
				x, y, rect.x, rect.y, rect.w, rect.h);
		if (lockEditor) g.fill(x, y, x + rect.w, y + rect.h, HIGHLIGHT);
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
	 * four-button configuration panel.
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
			drawConfig(g, i, x, topPos + conf.y - 1);
		}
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
		int tank = hoveredTank(mx, my);
		if (tank >= 0) {
			FluidStack fluid = menu.getClientTank(tank);
			List<Component> list = new ArrayList<>();
			if (fluid.isEmpty()) {
				list.add(GLLang.Backpack.TANK_EMPTY.get());
				list.add(GLLang.Backpack.TANK_AMOUNT.get(0, menu.getTankCapacity(tank)));
				list.add(GLLang.Backpack.TANK_HINT.get());
			} else {
				list.add(fluid.getHoverName());
				list.add(GLLang.Backpack.TANK_AMOUNT.get(fluid.getAmount(), menu.getTankCapacity(tank)));
			}
			g.renderComponentTooltip(font, list, mx, my);
			return;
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
