package dev.xkmc.gensokyolegacy.content.entity.behavior.module;

import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLBrains;
import dev.xkmc.gensokyolegacy.util.BrainUtils;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.schedule.Activity;

import java.util.Comparator;
import java.util.List;

/**
 * Offers a garland to a nearby player whose head slot is empty. This module only decides who and when;
 * {@code FairyGarlandTask} does the walk and the hand-over.
 * <p>
 * The offer is only made in her own free time - idle, play or at home - so a conversation, a meal or a
 * panic is never walked out on for a flower. There is no per-player record: a fairy will dress anybody
 * she is not hostile towards, and a player may collect as many garlands as fairies are willing to give.
 */
@SerialClass
public class FairyGarlandModule extends AbstractYoukaiModule {

	private static final ResourceLocation ID = GensokyoLegacy.loc("fairy_garland");

	/**
	 * Ticks before she thinks of it again, so one fairy cannot dress the same player twice in a row.
	 */
	private static final int COOLDOWN = 2400;
	/**
	 * Range in which a bare-headed player is noticed, and how often the players are looked at once the
	 * cooldown is over.
	 */
	private static final int RANGE = 8;
	private static final int SCAN = 20;
	/**
	 * Backstop on the offer memory, should the task never run; the task clears it on its own when done.
	 */
	private static final int OFFER_TTL = 200;

	@SerialField
	private int cooldown;

	public FairyGarlandModule(YoukaiEntity self) {
		super(ID, self);
	}

	@Override
	public void tickServer() {
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		if (self.tickCount % SCAN != 0) return;
		if (self.isAggressive() || self.isSleeping() || self.isPartying()) return;
		if (BrainUtils.hasMemory(self, GLBrains.MEM_GARLAND.get())) return;
		// already trailing somebody for a treat: one walk target at a time
		if (BrainUtils.hasMemory(self, MemoryModuleType.TEMPTING_PLAYER)) return;
		Activity activity = self.getBrain().getActiveNonCoreActivity().orElse(Activity.IDLE);
		if (activity != Activity.IDLE && activity != Activity.PLAY && activity != GLBrains.AT_HOME.get()) return;
		// NEAREST_PLAYERS is the nearby-player sensor's memory, so no sensor of our own is needed
		var found = self.getBrain().getMemory(MemoryModuleType.NEAREST_PLAYERS).orElse(List.of()).stream()
				.filter(EntitySelector.NO_SPECTATORS)
				.filter(p -> self.closerThan(p, RANGE) && self.hasLineOfSight(p))
				.filter(p -> p.getItemBySlot(EquipmentSlot.HEAD).isEmpty())
				.filter(p -> self.getData(p).filter(e -> FairyFeedModule.welcomed(e.data())).isPresent())
				.min(Comparator.comparingDouble(self::distanceToSqr));
		if (found.isEmpty()) return;
		BrainUtils.setForgettableMemory(self, GLBrains.MEM_GARLAND.get(), found.get(), OFFER_TTL);
		cooldown = COOLDOWN;
	}

}
