package dev.xkmc.gensokyolegacy.content.entity.dolls.behavior;

import com.google.gson.JsonParser;
import dev.xkmc.gensokyolegacy.content.entity.dolls.DollEntity;
import dev.xkmc.gensokyolegacy.content.entity.dolls.action.DollActionType;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;

/**
 * The toy trumpet: the doll plays a score of its own. The scheduler hands it the ticket while it is idle
 * and holding one, and each performance takes a random ten-second stretch of the first eighty seconds of
 * {@code th07_07}, converted from the MIDI by {@code tools/midi_to_score.py} into the asset the class
 * reads: notes at 20 TPS plus the pitch base they are centred on, so a MIDI note becomes the playback
 * pitch the sample can reach.
 *
 * @see "doc/design/doll/control.md"
 */
public class DollTrumpetBehavior extends DollBehavior {

	private static final String SCORE_PATH = "/assets/gensokyolegacy/trumpet/th07_07.json";

	/**
	 * One performance: ten seconds, starting on a note rather than mid-rest.
	 */
	private static final int WINDOW_TICKS = 200;

	/**
	 * The score, read once per process: it is mod content, never reloaded, and every doll shares it.
	 */
	@Nullable
	private static Score cache;

	private int index;
	private int ticks;
	private int end;

	@Override
	public DollActionType type() {
		return DollActionType.PERFORM;
	}

	@Override
	public boolean canUse(DollEntity doll) {
		return isServer(doll) && hand(doll).isPresent() && score() != null;
	}

	@Override
	public boolean canContinueToUse(DollEntity doll) {
		return ticks <= end && canUse(doll);
	}

	@Override
	public void start(DollEntity doll) {
		var match = hand(doll).orElse(null);
		Score score = score();
		if (match == null || score == null) return;
		ensureMainHand(doll, match);
		halt(doll);
		int[][] notes = score.notes();
		if (notes.length == 0) return;
		// open on a real note rather than mid-rest, and only on one that still leaves a full window
		int limit = score.length() - WINDOW_TICKS;
		int candidates = 0;
		while (candidates < notes.length && notes[candidates][0] <= limit) candidates++;
		index = doll.getRandom().nextInt(Math.max(1, candidates));
		ticks = notes[index][0];
		end = ticks + WINDOW_TICKS;
	}

	@Override
	public void tick(DollEntity doll) {
		Score score = score();
		if (score == null) return;
		int[][] notes = score.notes();
		while (index < notes.length && notes[index][0] <= ticks) {
			note(doll, score.base(), notes[index][1]);
			index++;
		}
		ticks++;
	}

	@Override
	public void stop(DollEntity doll) {
	}

	private static void note(DollEntity doll, int base, int midi) {
		if (!(doll.level() instanceof ServerLevel level)) return;
		float pitch = (float) Math.pow(2.0, (midi - base) / 12.0);
		level.playSound(null, doll.getX(), doll.getY(), doll.getZ(),
				GLSounds.TRUMPET.get(), SoundSource.NEUTRAL, 1.0F, pitch);
		// count 0 sends one particle at exactly this point, with the note colour read out of the offset
		// fields - the same trick vanilla's note block uses for a server-side note
		var random = doll.getRandom();
		Vec3 bell = doll.getEyePosition().add(doll.getLookAngle().scale(0.3));
		level.sendParticles(ParticleTypes.NOTE, bell.x, bell.y, bell.z, 0,
				random.nextInt(25) / 24.0, 0.0, 0.0, 1.0);
	}

	@Nullable
	private static Score score() {
		if (cache == null) cache = load();
		return cache;
	}

	@Nullable
	private static Score load() {
		try (var in = DollTrumpetBehavior.class.getResourceAsStream(SCORE_PATH)) {
			if (in == null) {
				GensokyoLegacy.LOGGER.warn("Missing trumpet score {}", SCORE_PATH);
				return null;
			}
			var root = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8))
					.getAsJsonObject();
			var arr = root.getAsJsonArray("notes");
			int[][] notes = new int[arr.size()][];
			for (int i = 0; i < notes.length; i++) {
				var pair = arr.get(i).getAsJsonArray();
				notes[i] = new int[]{pair.get(0).getAsInt(), pair.get(1).getAsInt()};
			}
			return new Score(root.get("base").getAsInt(), root.get("length").getAsInt(), notes);
		} catch (Exception e) {
			GensokyoLegacy.LOGGER.warn("Failed to read trumpet score {}", SCORE_PATH, e);
			return null;
		}
	}

	private record Score(int base, int length, int[][] notes) {
	}

}
