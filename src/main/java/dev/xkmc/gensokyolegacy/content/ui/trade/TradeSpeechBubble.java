package dev.xkmc.gensokyolegacy.content.ui.trade;

import dev.xkmc.gensokyolegacy.content.rpg.core.CodecRegistry;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeSpeech;
import dev.xkmc.gensokyolegacy.content.ui.util.DialogTypewriter;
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
	private static final long POP_MILLIS = 220;
	private static final float POP_START_SCALE = 0.6F;
	private static final float POP_MAX_SCALE = 1.04F;
	private static final float POP_BACK = 1.70158F;

	private @Nullable ResourceLocation hovered;
	private Optional<Component> hoverText = Optional.empty();
	private Optional<Component> feedbackText = Optional.empty();
	private long feedbackUntil;
	private long hoverRevision;
	private long feedbackRevision;
	private long visibleRevision = -1;
	private boolean feedbackVisible;
	private long popAt;
	private final DialogTypewriter typewriter = new DialogTypewriter();

	public void showFeedback(TradeMenu menu, ResourceLocation offerId, TradeSpeech.Trigger outcome) {
		feedbackText = choose(menu, offerId, outcome);
		feedbackUntil = Util.getMillis() + FEEDBACK_MILLIS;
		feedbackRevision++;
	}

	public void tick(TradeMenu menu) {
		if (visibleRevision < 0 || feedbackVisible && Util.getMillis() >= feedbackUntil) return;
		typewriter.tick(menu.character);
	}

	public void render(GuiGraphics g, Font font, TradeMenu menu, @Nullable ResourceLocation offerId,
			int left, int top, int screenHeight) {
		if (!Objects.equals(hovered, offerId)) {
			hovered = offerId;
			hoverText = offerId == null ? Optional.empty() : choose(menu, offerId, TradeSpeech.Trigger.HOVER);
			hoverRevision++;
		}
		long now = Util.getMillis();
		boolean showingFeedback = now < feedbackUntil && feedbackText.isPresent();
		var text = showingFeedback ? feedbackText : hoverText;
		int width = Math.min(144, Mth.floor((left - 12) / POP_MAX_SCALE));
		int padding = width < 72 ? BORDER + 1 : PADDING;
		float textScale = width < 72 ? 0.75F : 1F;
		if (text.isEmpty() || width <= padding * 2) {
			visibleRevision = -1;
			return;
		}
		var lines = font.split(text.get(), (int) ((width - padding * 2) / textScale));
		long revision = showingFeedback ? feedbackRevision : hoverRevision;
		if (visibleRevision != revision || feedbackVisible != showingFeedback) {
			visibleRevision = revision;
			feedbackVisible = showingFeedback;
			popAt = now;
			typewriter.reset(lines);
		}
		int height = Math.max(24, Mth.ceil(lines.size() * font.lineHeight * textScale) + padding * 2);
		float fitScale = Math.min(1F, (screenHeight - 8) / (height * POP_MAX_SCALE));
		float halfHeight = height * fitScale / 2;
		float centerY = Mth.clamp(top + 36 + halfHeight,
				4 + halfHeight * POP_MAX_SCALE, screenHeight - 4 - halfHeight * POP_MAX_SCALE);
		float scale = fitScale * popScale(now);
		g.pose().pushPose();
		g.pose().translate(left - 8, centerY, 250);
		g.pose().scale(scale, scale, 1);
		g.pose().translate(-width, -height / 2F, 0);
		drawFrame(g, 0, 0, width, height);
		g.pose().translate(padding, padding, 0);
		g.pose().scale(textScale, textScale, 1);
		int remaining = typewriter.visibleChars();
		for (int i = 0; i < lines.size() && remaining > 0; i++) {
			var line = lines.get(i);
			int length = DialogTypewriter.countChars(line);
			g.drawString(font, length <= remaining ? line : DialogTypewriter.truncate(line, remaining),
					0, i * font.lineHeight, 0x20252B, false);
			remaining -= length;
		}
		g.pose().popPose();
	}

	private float popScale(long now) {
		float t = Mth.clamp((now - popAt) / (float) POP_MILLIS, 0, 1) - 1;
		float eased = 1 + (POP_BACK + 1) * t * t * t + POP_BACK * t * t;
		return Math.min(POP_MAX_SCALE, POP_START_SCALE + (1 - POP_START_SCALE) * eased);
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
