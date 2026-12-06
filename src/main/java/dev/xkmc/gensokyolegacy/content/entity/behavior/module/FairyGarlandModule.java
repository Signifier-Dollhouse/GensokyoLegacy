package dev.xkmc.gensokyolegacy.content.entity.behavior.module;

import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiEntity;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLBrains;
import dev.xkmc.gensokyolegacy.util.BrainUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * The chance that a meal is answered with a wreath on top of the usual gift. Rolled once per feeding by
 * {@link FairyFeedModule#feed}; the walk and the hand-over are {@code FairyGarlandTask}'s.
 * <p>
 * Only a welcomed dish counts - food thrown at an enemy is no occasion for a present - and only a bare
 * head can be dressed. There is no per-player record: the roll is the only limit, so a player may
 * collect as many wreaths as fairies are willing to hand out.
 */
public class FairyGarlandModule extends AbstractYoukaiModule {

	private static final ResourceLocation ID = GensokyoLegacy.loc("fairy_garland");

	/**
	 * One meal in four.
	 */
	private static final int CHANCE = 4;
	/**
	 * How long the offer survives: the chew plus a walk, since FEAST holds the offer until the meal ends.
	 */
	private static final int OFFER_TTL = 400;

	public FairyGarlandModule(YoukaiEntity self) {
		super(ID, self);
	}

	/**
	 * Called once for every dish she accepts. The roll lives here rather than in the feed module so the
	 * odds and the head-slot rule stay with the thing that acts on them.
	 */
	public void onFed(ServerPlayer player, boolean welcomed) {
		if (!welcomed) return;
		if (!player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) return;
		if (self.getRandom().nextInt(CHANCE) != 0) return;
		BrainUtils.setForgettableMemory(self, GLBrains.MEM_GARLAND.get(), player, OFFER_TTL);
	}

}
