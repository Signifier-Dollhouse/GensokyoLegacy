package dev.xkmc.gensokyolegacy.content.attachment.home.structure;

import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import org.jetbrains.annotations.Nullable;

/**
 * Main-thread only: filled from the chunk tick, drained from entity tasks and packets.
 */
@SerialClass
public class AbnormalCache {

	@SerialField
	final IntOpenHashSet air = new IntOpenHashSet();
	@SerialField
	final IntOpenHashSet primary = new IntOpenHashSet();
	@SerialField
	final IntOpenHashSet secondary = new IntOpenHashSet();

	public void addAir(int step) {
		air.add(step);
	}

	public void addPrimary(int step) {
		primary.add(step);
	}

	public void addSecondary(int step) {
		secondary.add(step);
	}

	public void clear() {
		air.clear();
		primary.clear();
		secondary.clear();
	}

	public int @Nullable [] pop(int count, FixStage stage) {
		if (!air.isEmpty()) {
			return pop(air, count);
		}
		if (stage == FixStage.PATH)
			return null;
		if (!primary.isEmpty()) {
			return pop(primary, count);
		}
		if (stage == FixStage.PRIMARY)
			return null;
		if (!secondary.isEmpty()) {
			return pop(secondary, count);
		}
		return null;
	}

	private int[] pop(IntOpenHashSet set, int count) {
		int[] ans = new int[Math.min(count, set.size())];
		var it = set.intIterator();
		for (int i = 0; i < ans.length && it.hasNext(); i++) {
			ans[i] = it.nextInt();
			it.remove();
		}
		return ans;
	}

}
