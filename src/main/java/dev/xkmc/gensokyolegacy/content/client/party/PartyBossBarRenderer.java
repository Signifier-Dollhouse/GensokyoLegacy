package dev.xkmc.gensokyolegacy.content.client.party;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

/**
 * Replaces the vanilla boss bar with the party frame for the bars {@code PartyBossBar} creates.
 * The server bar carries no style of its own, so the title's translation key is the tag.
 *
 * @see "doc/design/party/bossbar.md"
 */
public class PartyBossBarRenderer {

	private static final ResourceLocation BAR = GensokyoLegacy.loc("textures/gui/sprites/boss_bar/party_bar.png");
	private static final ResourceLocation OVERLAY = GensokyoLegacy.loc("textures/gui/sprites/boss_bar/party_overlay.png");
	private static final int WIDTH = 182;
	private static final int HEIGHT = 5;

	public static void render(CustomizeGuiOverlayEvent.BossEventProgress event) {
		Component name = event.getBossEvent().getName();
		if (!isPartyBar(name)) return;
		GuiGraphics g = event.getGuiGraphics();
		int x = event.getX();
		int y = event.getY();
		RenderSystem.enableBlend();
		g.blit(BAR, x, y, 0, 0, WIDTH, HEIGHT, 256, 16);
		int progress = Mth.lerpDiscrete(event.getBossEvent().getProgress(), 0, WIDTH);
		if (progress > 0) g.blit(BAR, x, y, 0, HEIGHT, progress, HEIGHT, 256, 16);
		g.blit(OVERLAY, x, y - 2, 3, 0, WIDTH, 12, 256, 16);
		RenderSystem.disableBlend();
		int textWidth = Minecraft.getInstance().font.width(name);
		g.drawString(Minecraft.getInstance().font, name, g.guiWidth() / 2 - textWidth / 2, y - 9, 16777215);
		event.setCanceled(true);
	}

	private static boolean isPartyBar(Component name) {
		if (!(name.getContents() instanceof TranslatableContents text)) return false;
		String key = text.getKey();
		return key.equals(GLLang.Party.BOSS_BAR_CHARACTER.key()) || key.equals(GLLang.Party.BOSS_BAR_GENERIC.key());
	}

}
