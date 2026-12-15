package dev.xkmc.gensokyolegacy.content.entity.characters.fairy;

import dev.xkmc.gensokyolegacy.content.entity.behavior.module.AbstractYoukaiModule;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.resources.ResourceLocation;

/**
 * The flowers a plain fairy has gathered toward a garland, and the pacing of the search that
 * gathers them. The counts and timings live in {@code GLModConfig.SERVER} under
 * {@code fairy_garland}, defaulting to eight flowers, a ten-second pause between them and a
 * minute of faster scanning after a meal.
 *
 * @see "doc/design/youkai/fairy_garland.md"
 */
@SerialClass
public class FairyGarlandModule extends AbstractYoukaiModule {

	private static final ResourceLocation ID = GensokyoLegacy.loc("fairy_garland");

	/**
	 * A fed fairy scans more columns per tick for this long.
	 */
	private static final int FED_BOOST = 1200;

	private final PlainFairyEntity fairy;

	@SerialField
	private int gathered;
	@SerialField
	private int gatherCoolDown;
	@SerialField
	private int flowerMissTicks;
	@SerialField
	private int boostTicks;

	public FairyGarlandModule(PlainFairyEntity fairy) {
		super(ID, fairy);
		this.fairy = fairy;
	}

	/**
	 * Whether the flower search may start a run: a garland already ends it, and the
	 * collection cooldown is the pause between two flowers.
	 */
	public boolean maySearch() {
		return !fairy.hasGarland() && gatherCoolDown <= 0;
	}

	/**
	 * Columns sampled per brain tick. Feeding is the only acceleration.
	 */
	public int scanRate() {
		return boostTicks > 0
				? GLModConfig.SERVER.fairyBoostedScanRate.get()
				: GLModConfig.SERVER.fairyScanRate.get();
	}

	/**
	 * Whether a long fruitless search has made grass the better target.
	 */
	public boolean wantsGrass() {
		return flowerMissTicks >= GLModConfig.SERVER.fairyFlowerTimeout.get();
	}

	public void onFed() {
		boostTicks = FED_BOOST;
	}

	public void onFlowerGathered() {
		gatherCoolDown = GLModConfig.SERVER.fairyGatherCooldown.get();
		flowerMissTicks = 0;
		if (++gathered < GLModConfig.SERVER.fairyFlowersToGarland.get()) return;
		gathered = 0;
		fairy.setGarland(true);
	}

	/**
	 * Bonemeal is the fallback, not a collection: it resets the clock so the flowers it
	 * grows get a fresh search instead of immediately counting as another failure.
	 */
	public void onBonemealUsed() {
		flowerMissTicks = 0;
	}

	/**
	 * The clock toward the grass fallback runs on its own, so it is real time rather than a
	 * count of search attempts, which a strolling fairy would stretch out.
	 */
	@Override
	public void tickServer() {
		if (gatherCoolDown > 0) gatherCoolDown--;
		if (boostTicks > 0) boostTicks--;
		if (maySearch() && flowerMissTicks < GLModConfig.SERVER.fairyFlowerTimeout.get()) flowerMissTicks++;
	}

}
