package dev.xkmc.gensokyolegacy.content.item.backpack;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackOpenStorage;
import dev.xkmc.gensokyolegacy.content.item.common.SlotOverlayScreen;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.l2library.base.menu.base.BaseContainerScreen;
import dev.xkmc.l2library.base.menu.base.MenuLayoutConfig;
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
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Page screen: sidebar modes, open-storage tanks and the fluid columns.
 *
 * @see "doc/design/item/backpack_upgrades.md"
 */
public class BackpackScreen extends BaseContainerScreen<BackpackMenu> implements SlotOverlayScreen {

	private static final int WIDTH = 219;
	private static final int SIDEBAR_X = 199;
	private static final int SIDEBAR_Y = 19;
	private static final int SIDEBAR_PITCH = 18;
	private static final int SIDEBAR_SIZE = 16;
	private static final int ROW_FUNCTION = 0;
	private static final int ROW_STORAGE = 1;
	private static final int ROW_LOCKED = 2;
	private static final int ROW_LOCK = 4;
	private static final int ROW_DELETE = 5;
	private static final int CONFIG_X = 1;
	private static final int CONFIG_Y = 2;
	private static final int CONFIG_W = 7;
	private static final int CONFIG_H = 8;
	private static final int CONFIG_STEP = 9;
	private static final int TANK_INNER_TOP = 2;
	private static final int INVENTORY_LABEL_X = 30;
	private static final int INVENTORY_LABEL_Y = 132;
	private static final int TITLE_Y = 4;
	private static final int VEIL = 0x804B5C8E;

	private enum ToggleMode { NONE, LOCK, DELETE }

	private ToggleMode mode = ToggleMode.NONE;

	public BackpackScreen(BackpackMenu cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
		this.imageWidth = WIDTH;
	}

	private ResourceLocation texture() {
		return menu.layout().getTexture();
	}

	private void switchPage(BackpackPage page) {
		if (menu.getPage() == page) return;
		click(BackpackMenu.PAGE_BUTTON + page.ordinal());
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partial) {
		super.render(g, mx, my, partial);
		if (mode != ToggleMode.NONE) {
			ResourceLocation texture = texture();
			String sprite = mode == ToggleMode.LOCK ? "bp_lock_icon" : "bp_delete_icon";
			MenuLayoutConfig.Rect rect = menu.layout().getSide(sprite);
			drawIcon(g, texture, rect, mx - rect.w / 2, my - rect.h / 2);
		}
	}

	@Override
	protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
		menu.layout().getRenderer(this).start(g);
		if (menu.getPage() == BackpackPage.OPEN) {
			drawDollSlots(g);
			drawTanks(g);
		}
		drawSidebar(g, mx, my);
	}

	private void drawSidebar(GuiGraphics g, int mx, int my) {
		ResourceLocation texture = texture();
		boolean open = menu.getPage() == BackpackPage.OPEN;
		boolean canDelete = open || menu.getPage() == BackpackPage.SECURED;
		boolean canSecure = BackpackPage.SECURED.allowed(menu.getKind());
		drawSideButton(g, texture, ROW_FUNCTION, "bp_function", true, open, mx, my);
		drawSideButton(g, texture, ROW_STORAGE, "bp_storage", canSecure, !open, mx, my);
		drawSideSprite(g, texture, "bp_locked", SIDEBAR_X, SIDEBAR_Y + ROW_LOCKED * SIDEBAR_PITCH);
		drawSideSprite(g, texture, "bp_locked", SIDEBAR_X, SIDEBAR_Y + (ROW_LOCKED + 1) * SIDEBAR_PITCH);
		drawSideButton(g, texture, ROW_LOCK, "bp_lock", open, open && mode == ToggleMode.LOCK, mx, my);
		drawSideButton(g, texture, ROW_DELETE, "bp_delete", canDelete, canDelete && mode == ToggleMode.DELETE, mx, my);
	}

	private void drawSideButton(GuiGraphics g, ResourceLocation texture, int row, String key,
								boolean available, boolean selected, int mx, int my) {
		int x = SIDEBAR_X;
		int y = SIDEBAR_Y + row * SIDEBAR_PITCH;
		if (!available) {
			drawSideSprite(g, texture, "bp_locked", x, y);
			return;
		}
		boolean hovered = isHovering(x, y, SIDEBAR_SIZE, SIDEBAR_SIZE, mx, my);
		String sprite = key + (selected ? "_3" : hovered ? "_2" : "_1");
		drawSideSprite(g, texture, sprite, x, y);
	}

	private void drawSideSprite(GuiGraphics g, ResourceLocation texture, String sprite, int x, int y) {
		MenuLayoutConfig.Rect rect = menu.layout().getSide(sprite);
		if (rect.w <= 0) return;
		g.blit(texture, leftPos + x, topPos + y, rect.x, rect.y, rect.w, rect.h);
	}

	private static void drawIcon(GuiGraphics g, ResourceLocation texture, MenuLayoutConfig.Rect rect, int x, int y) {
		if (rect.w <= 0) return;
		g.blit(texture, x, y, rect.x, rect.y, rect.w, rect.h);
	}

	// The doll slots only appear while their upgrade is installed; the grid cells underneath stay open otherwise.
	private void drawDollSlots(GuiGraphics g) {
		if (!menu.hasDollUpgrade()) return;
		MenuLayoutConfig.Rect rect = menu.layout().getComp("doll");
		if (rect.w <= 0) return;
		var renderer = menu.layout().getRenderer(this);
		for (int row = 0; row < rect.ry; row++)
			for (int col = 0; col < rect.rx; col++)
				renderer.draw(g, "doll", "bp_doll", col * rect.w - 1, row * rect.h - 1);
	}

	/**
	 * The rightmost columns of the open grid are one tank each: five rows of fluid rendering and a
	 * two-button swap panel.
	 */
	private void drawTanks(GuiGraphics g) {
		MenuLayoutConfig.Rect open = menu.layout().getComp("open");
		MenuLayoutConfig.Rect fluid = menu.layout().getComp("fluid");
		MenuLayoutConfig.Rect conf = menu.layout().getComp("fluid_config");
		MenuLayoutConfig.Rect slot = menu.layout().getSide("bp_tank");
		ResourceLocation texture = texture();
		int count = menu.tankCount();
		int height = fluid.h * fluid.ry;
		for (int i = 0; i < count; i++) {
			int col = BackpackOpenStorage.COLUMNS - count + i;
			int x = leftPos + open.x + col * open.w - 1;
			int y = topPos + fluid.y - 1;
			g.blit(texture, x, y, slot.x, slot.y, slot.w, slot.h);
			drawFluid(g, i, x, y, height);
			if (menu.isTankLocked(i)) drawTankLock(g, texture, slot, x, y);
			drawConfig(g, i, x, topPos + conf.y - 1);
		}
	}

	private void drawTankLock(GuiGraphics g, ResourceLocation texture, MenuLayoutConfig.Rect slot, int x, int y) {
		MenuLayoutConfig.Rect icon = menu.layout().getSide("bp_lock_icon");
		drawIcon(g, texture, icon, x + (slot.w - icon.w) / 2, y + (slot.w - icon.h) / 2);
	}

	private int hoveredTank(double mx, double my) {
		if (menu.getPage() != BackpackPage.OPEN) return -1;
		MenuLayoutConfig.Rect fluid = menu.layout().getComp("fluid");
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
		int fillMax = height - TANK_INNER_TOP - 1;
		int fill = Math.max(1, Math.round(fillMax * Math.min(cap, fluid.getAmount()) / cap));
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
		BufferBuilder buffer = Tesselator.getInstance().getBuilder();
		buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		int left = x + 1;
		int right = left + 16;
		int bottom = y + height - 1;
		float u0 = sprite.getU0();
		float u1 = sprite.getU1();
		for (int drawn = 0; drawn < fill; ) {
			int tile = Math.min(16, fill - drawn);
			int top = bottom - drawn - tile;
			float v0 = sprite.getV((16 - tile) / 16f);
			float v1 = sprite.getV(1f);
			buffer.vertex(matrix, left, top, 0).uv(u0, v0).color(red, green, blue, 1f).endVertex();
			buffer.vertex(matrix, left, top + tile, 0).uv(u0, v1).color(red, green, blue, 1f).endVertex();
			buffer.vertex(matrix, right, top + tile, 0).uv(u1, v1).color(red, green, blue, 1f).endVertex();
			buffer.vertex(matrix, right, top, 0).uv(u1, v0).color(red, green, blue, 1f).endVertex();
			drawn += tile;
		}
		BufferUploader.drawWithShader(buffer.end());
	}

	private void drawConfig(GuiGraphics g, int index, int x, int y) {
		ResourceLocation texture = texture();
		for (int b = 0; b < BackpackMenu.TANK_ACTIONS; b++) {
			int bx = x + CONFIG_X + b * CONFIG_STEP;
			int by = y + CONFIG_Y;
			String sprite = b == 0 ? "bp_fluid_left_1" : "bp_fluid_right_1";
			MenuLayoutConfig.Rect rect = menu.layout().getSide(sprite);
			drawIcon(g, texture, rect, bx, by);
		}
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		Component title = menu.getPage() == BackpackPage.OPEN
				? menu.getKind().openLabel() : menu.getPage().title();
		g.drawString(font, title, (imageWidth - font.width(title)) / 2, TITLE_Y, 0xEAF2FF, true);
		g.drawString(font, playerInventoryTitle, INVENTORY_LABEL_X, INVENTORY_LABEL_Y, 0x4A3B2E, false);
	}

	@Override
	public boolean renderSlotBefore(GuiGraphics g, Slot slot) {
		int index = openIndex(slot);
		if (index >= 0 && slot.isActive()) {
			ResourceLocation texture = texture();
			if (menu.isAppointedOpenSlot(index)) {
				MenuLayoutConfig.Rect fuel = menu.layout().getSide("bp_fuel");
				g.blit(texture, slot.x - 1, slot.y - 1, fuel.x, fuel.y, fuel.w, fuel.h);
			}
			ItemStack lock = menu.getSlot(BackpackMenu.OPEN_MIRROR_START + index).getItem();
			if (!lock.isEmpty()) {
				int x = slot.x - 1;
				int y = slot.y - 1;
				if (slot.getItem().isEmpty()) {
					g.renderFakeItem(lock, slot.x, slot.y);
					g.fillGradient(RenderType.guiOverlay(), slot.x, slot.y, slot.x + 16, slot.y + 16,
							VEIL, VEIL, 0);
				}
				MenuLayoutConfig.Rect frame = menu.layout().getSide("bp_lock_frame");
				g.blit(texture, x, y, frame.x, frame.y, frame.w, frame.h);
			}
		}
		return false;
	}

	private int openIndex(Slot slot) {
		if (menu.getPage() != BackpackPage.OPEN) return -1;
		if (slot.index < BackpackMenu.OPEN_STORAGE_START || slot.index >= BackpackMenu.OPEN_DOLL_START) return -1;
		return slot.index - BackpackMenu.OPEN_STORAGE_START;
	}

	private int hoveredStorageSlot(double mx, double my) {
		int start;
		int count;
		switch (menu.getPage()) {
			case OPEN -> {
				start = BackpackMenu.OPEN_STORAGE_START;
				count = BackpackMenu.OPEN_SIZE;
			}
			case SECURED -> {
				start = BackpackMenu.SECURED_STORAGE_START;
				count = BackpackMenu.SECURED_SIZE;
			}
			default -> {
				return -1;
			}
		}
		for (int i = 0; i < count; i++) {
			Slot slot = menu.getSlot(start + i);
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
	 * Returns the menu button id for the hovered 7x8 swap button, or -1.
	 */
	private int hoveredConfig(double mx, double my) {
		if (menu.getPage() != BackpackPage.OPEN) return -1;
		MenuLayoutConfig.Rect conf = menu.layout().getComp("fluid_config");
		int count = menu.tankCount();
		for (int i = 0; i < count; i++) {
			int col = BackpackOpenStorage.COLUMNS - count + i;
			int bx = conf.x + col * conf.w - 1 + CONFIG_X;
			int by = conf.y - 1 + CONFIG_Y;
			for (int b = 0; b < BackpackMenu.TANK_ACTIONS; b++) {
				int x = bx + b * CONFIG_STEP;
				if (isHovering(x, by, CONFIG_W, CONFIG_H, mx, my))
					return BackpackMenu.TANK_CONFIG + i * BackpackMenu.TANK_ACTIONS + b;
			}
		}
		return -1;
	}

	private boolean isLocked(int index) {
		return !menu.getSlot(BackpackMenu.OPEN_MIRROR_START + index).getItem().isEmpty();
	}

	private boolean hoveringSidebarRow(int row, double mx, double my) {
		return isHovering(SIDEBAR_X, SIDEBAR_Y + row * SIDEBAR_PITCH, SIDEBAR_SIZE, SIDEBAR_SIZE, mx, my);
	}

	private void toggleMode(ToggleMode target) {
		mode = mode == target ? ToggleMode.NONE : target;
	}

	private boolean clickSidebar(double mx, double my) {
		boolean open = menu.getPage() == BackpackPage.OPEN;
		if (hoveringSidebarRow(ROW_FUNCTION, mx, my)) {
			if (!open) switchPage(BackpackPage.OPEN);
			return true;
		}
		if (hoveringSidebarRow(ROW_STORAGE, mx, my)) {
			if (open && BackpackPage.SECURED.allowed(menu.getKind())) switchPage(BackpackPage.SECURED);
			return true;
		}
		if (hoveringSidebarRow(ROW_LOCKED, mx, my) || hoveringSidebarRow(ROW_LOCKED + 1, mx, my)) return true;
		if (hoveringSidebarRow(ROW_LOCK, mx, my)) {
			if (open) toggleMode(ToggleMode.LOCK);
			return true;
		}
		if (hoveringSidebarRow(ROW_DELETE, mx, my)) {
			if (open || menu.getPage() == BackpackPage.SECURED) toggleMode(ToggleMode.DELETE);
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 || button == 1) {
			if (clickSidebar(mx, my)) return true;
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
				int open = hoveredStorageSlot(mx, my);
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
			} else if (menu.getPage() == BackpackPage.SECURED && mode == ToggleMode.DELETE) {
				int secured = hoveredStorageSlot(mx, my);
				if (secured >= 0) {
					if (!menu.getSlot(BackpackMenu.SECURED_STORAGE_START + secured).getItem().isEmpty()) {
						click(BackpackMenu.OPEN_CONFIG + secured * BackpackMenu.OPEN_ACTIONS + BackpackMenu.DELETE_ACTION);
					}
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	protected void renderTooltip(GuiGraphics g, int mx, int my) {
		boolean open = menu.getPage() == BackpackPage.OPEN;
		if (hoveringSidebarRow(ROW_FUNCTION, mx, my)) {
			if (!open) g.renderTooltip(font, GLLang.Backpack.PAGE_OPEN.get(), mx, my);
			return;
		}
		if (hoveringSidebarRow(ROW_STORAGE, mx, my)) {
			if (open && BackpackPage.SECURED.allowed(menu.getKind()))
				g.renderTooltip(font, GLLang.Backpack.PAGE_SECURED.get(), mx, my);
			return;
		}
		if (hoveringSidebarRow(ROW_LOCKED, mx, my) || hoveringSidebarRow(ROW_LOCKED + 1, mx, my)) return;
		if (hoveringSidebarRow(ROW_LOCK, mx, my)) {
			if (open) g.renderTooltip(font, GLLang.Backpack.LOCK_MODE.get(), mx, my);
			return;
		}
		if (hoveringSidebarRow(ROW_DELETE, mx, my)) {
			if (open || menu.getPage() == BackpackPage.SECURED)
				g.renderTooltip(font, GLLang.Backpack.DELETE_MODE.get(), mx, my);
			return;
		}
		if (open) {
			int openIdx = hoveredStorageSlot(mx, my);
			if (openIdx >= 0) {
				if (mode == ToggleMode.LOCK) {
					Component key = isLocked(openIdx) ? GLLang.Backpack.UNLOCK.get() : GLLang.Backpack.LOCK.get();
					g.renderTooltip(font, key, mx, my);
					return;
				}
				ItemStack lock = menu.getSlot(BackpackMenu.OPEN_MIRROR_START + openIdx).getItem();
				if (!lock.isEmpty()) {
					ItemStack hovered = menu.getSlot(BackpackMenu.OPEN_STORAGE_START + openIdx).getItem();
					List<Component> list = new ArrayList<>();
					if (!hovered.isEmpty()) list.addAll(getTooltipFromContainerItem(hovered));
					list.add(GLLang.Backpack.LOCKED.get(lock.getDisplayName()));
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
					list.add(fluid.getDisplayName());
					list.add(GLLang.Backpack.TANK_AMOUNT.get(fluid.getAmount(), menu.getTankCapacity(tank)));
				}
				FluidStack lock = menu.getClientTankLock(tank);
				if (!lock.isEmpty()) list.add(GLLang.Backpack.LOCKED.get(lock.getDisplayName()));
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
