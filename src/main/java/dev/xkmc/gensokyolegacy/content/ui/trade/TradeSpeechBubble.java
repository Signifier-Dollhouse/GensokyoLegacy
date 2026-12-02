package dev.xkmc.gensokyolegacy.content.ui.trade;

import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeSpeech;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;

/**
 * A stable hover line and timed trade feedback, inside the fairy bubble's frame.
 * @see "doc/design/trade_speech.md"
 */
public class TradeSpeechBubble {

	private static final ResourceLocation TEXTURE = GensokyoLegacy.loc("textures/bubble/bubble.png");
	private static final int BORDER = 3;
	private static final int PADDING = 8;
	private static final long FEEDBACK_MILLIS = 4000;

	private @Nullable ResourceLocation hovered;
	private Optional<Component> hoverText = Optional.empty();
	private Optional<Component> feedbackText = Optional.empty();
	private long feedbackUntil;

	public void showFeedback(TradeMenu menu, ResourceLocation offerId, TradeSpeech.Trigger outcome) {
		feedbackText = choose(menu, offerId, outcome);
		feedbackUntil = Util.getMillis() + FEEDBACK_MILLIS;
	}

	public void render(GuiGraphics g, Font font, TradeMenu menu, @Nullable ResourceLocation offerId,
			int left, int top, int screenHeight) {
		if (!Objects.equals(hovered, offerId)) {
			hovered = offerId;
			hoverText = offerId == null ? Optional.empty() : choose(menu, offerId, TradeSpeech.Trigger.HOVER);
		}
		var text = Util.getMillis() < feedbackUntil && feedbackText.isPresent() ? feedbackText : hoverText;
		int width = Math.min(144, left - 12);
		int padding = width < 72 ? BORDER + 1 : PADDING;
		float scale = width < 72 ? 0.75F : 1F;
		if (text.isEmpty() || width <= padding * 2) return;
		var lines = font.split(text.get(), (int) ((width - padding * 2) / scale));
		int height = Math.max(24, Mth.ceil(lines.size() * font.lineHeight * scale) + padding * 2);
		int x = left - width - 8;
		int y = Mth.clamp(top + 36, 4, Math.max(4, screenHeight - height - 4));
		g.pose().pushPose();
		g.pose().translate(0, 0, 250);
		drawFrame(g, x, y, width, height);
		g.pose().translate(x + padding, y + padding, 0);
		g.pose().scale(scale, scale, 1);
		for (int i = 0; i < lines.size(); i++)
			g.drawString(font, lines.get(i), 0, i * font.lineHeight, 0x20252B, false);
		g.pose().popPose();
	}

	private static Optional<Component> choose(TradeMenu menu, ResourceLocation id, TradeSpeech.Trigger trigger) {
		var access = menu.player.level().registryAccess();
		var offer = CodecRegistry.TRADE.get(access, id);
		if (offer == null) return Optional.empty();
		return TradeSpeech.choose(access, id, offer.value(), trigger, menu.player.getRandom());
	}

	private static void drawFrame(GuiGraphics g, int x, int y, int width, int height) {
		int[] sourceX = {0, BORDER, 48 - BORDER};
		int[] sourceY = {0, BORDER, 24 - BORDER};
		int[] sourceW = {BORDER, 48 - BORDER * 2, BORDER};
		int[] sourceH = {BORDER, 24 - BORDER * 2, BORDER};
		int[] targetX = {x, x + BORDER, x + width - BORDER};
		int[] targetY = {y, y + BORDER, y + height - BORDER};
		int[] targetW = {BORDER, width - BORDER * 2, BORDER};
		int[] targetH = {BORDER, height - BORDER * 2, BORDER};
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 3; col++) {
				g.blit(TEXTURE, targetX[col], targetY[row], targetW[col], targetH[row],
						sourceX[col], sourceY[row], sourceW[col], sourceH[row], 256, 256);
			}
		}
	}

}
