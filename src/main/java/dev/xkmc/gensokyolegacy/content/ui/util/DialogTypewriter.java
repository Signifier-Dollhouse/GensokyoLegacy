package dev.xkmc.gensokyolegacy.content.ui.util;

import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.init.registrate.GLSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.DoubleConsumer;

/** Code-point reveal and character voices shared by dialogs and shop bubbles. */
public class DialogTypewriter {

	/**
	 * Typewriter speed in characters per tick; dialogs let a click or key finish the text before showing options.
	 */
	private static final float TYPE_SPEED = 1.5F;

	/**
	 * Blips follow a stride of {@link #BLIP_STRIDE_MIN} to {@link #BLIP_STRIDE_MAX} characters.
	 * Semitone offsets give the voice variation rather than a flat pitch.
	 */
	private static final int[] BLIP_SEMITONES = {0, -2, 1, -1, 2};
	private static final float BLIP_VOLUME = 0.15F;
	private static final int BLIP_STRIDE_MIN = 2;
	private static final int BLIP_STRIDE_MAX = 3;

	/** Revealed and total code points; {@code typedTotal} is -1 before layout, or 0 for absent text. */
	private float typedChars;
	private int typedTotal = -1;

	/** Body text as flat code points, so a reveal can tell a glyph from a space. */
	private int[] glyphs = new int[0];
	private final RandomSource blipRandom = RandomSource.create();

	/** Characters left before the next blip, so the voice runs on a stride. */
	private int blipCountdown;

	public boolean isInitialized() {
		return typedTotal >= 0;
	}

	public void reset(List<FormattedCharSequence> lines) {
		glyphs = flatten(lines);
		typedTotal = glyphs.length;
		typedChars = 0;
		blipCountdown = 0;
	}

	public boolean isTyping() {
		return typedTotal > 0 && typedChars < typedTotal;
	}

	public int visibleChars() {
		return isTyping() ? (int) typedChars : Integer.MAX_VALUE;
	}

	public void finish() {
		if (typedTotal > 0) typedChars = typedTotal;
	}

	public void tick(@Nullable YoukaiEntity character) {
		tick(pitch -> playBlip(character, (float) pitch));
	}

	void tick(DoubleConsumer voice) {
		if (!isTyping()) return;
		int from = (int) typedChars;
		typedChars = Math.min(typedTotal, typedChars + TYPE_SPEED);
		blip(from, (int) typedChars, voice);
	}

	/**
	 * Voices new glyphs on a stride of {@link #BLIP_STRIDE_MIN} to {@link #BLIP_STRIDE_MAX} characters.
	 * Spaces do not advance the stride, and at most one blip is voiced per tick.
	 */
	private void blip(int from, int to, DoubleConsumer output) {
		boolean voice = false;
		for (int i = from; i < to && i < glyphs.length; i++) {
			if (Character.isWhitespace(glyphs[i])) continue;
			if (--blipCountdown > 0) continue;
			blipCountdown = BLIP_STRIDE_MIN + blipRandom.nextInt(BLIP_STRIDE_MAX - BLIP_STRIDE_MIN + 1);
			voice = true;
		}
		if (voice)
			output.accept(Math.pow(2.0, BLIP_SEMITONES[blipRandom.nextInt(BLIP_SEMITONES.length)] / 12.0));
	}

	private static void playBlip(@Nullable YoukaiEntity character, float pitch) {
		// VOICE gives frequent dialogue blips their own volume slider; SimpleSoundInstance.forUI uses MASTER.
		var sound = character == null ? GLSounds.DIALOG_CHAT_REGULAR.get() : character.getDialogChatSound();
		Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(
				sound.getLocation(), SoundSource.VOICE, BLIP_VOLUME, pitch,
				SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
	}

	/** Number of laid-out characters, counted the same way {@link #truncate} counts them. */
	public static int countChars(List<FormattedCharSequence> lines) {
		int total = 0;
		for (var line : lines) total += countChars(line);
		return total;
	}

	/** The body text as a flat array of code points, in drawing order. */
	private static int[] flatten(List<FormattedCharSequence> lines) {
		int[] out = new int[countChars(lines)];
		int[] at = {0};
		for (var line : lines) {
			line.accept((index, style, codePoint) -> {
				out[at[0]++] = codePoint;
				return true;
			});
		}
		return out;
	}

	public static int countChars(FormattedCharSequence line) {
		int[] count = {0};
		line.accept((index, style, codePoint) -> {
			count[0]++;
			return true;
		});
		return count[0];
	}

	/**
	 * The first {@code limit} code points, forwarding sink calls unchanged: index, style and code point.
	 * The partial line is drawn exactly like the full one, just cut short.
	 */
	public static FormattedCharSequence truncate(FormattedCharSequence line, int limit) {
		if (limit <= 0) return FormattedCharSequence.EMPTY;
		return sink -> {
			int[] count = {0};
			return line.accept((index, style, codePoint) -> {
				if (count[0] >= limit) return false;
				count[0]++;
				return sink.accept(index, style, codePoint);
			});
		};
	}

}
