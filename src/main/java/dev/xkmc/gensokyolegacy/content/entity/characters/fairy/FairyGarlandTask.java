package dev.xkmc.gensokyolegacy.content.entity.characters.fairy;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiAnim;
import dev.xkmc.gensokyolegacy.init.registrate.GLBrains;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.util.BrainUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * Walks up to the player in {@link GLBrains#MEM_GARLAND} with a wreath in her hand and puts it on their
 * head, once she is within reach and the slot is still empty. The wreath is the one she is wearing:
 * it leaves her head on the same tick it lands on the player's, so a bare fairy cannot hand one over
 * and a garlanded one is bare again afterwards.
 * <p>
 * Registered on her own free time only, so the walk is abandoned the moment anything outranks it; the
 * offer memory is cleared here rather than left to expire, so a second offer can follow at once.
 *
 * @see "doc/design/youkai/fairy_garland.md"
 */
public class FairyGarlandTask extends Behavior<PlainFairyEntity> {

	/**
	 * How close she has to be to reach over, flat: she hovers, so the vertical gap is not distance.
	 */
	private static final double REACH = 2.5;
	/**
	 * She does not chase a player past this; the offer lapses instead.
	 */
	private static final double GIVE_UP_RANGE = 32;
	/**
	 * A walk that has not arrived by then is given up on, matching the offer memory's own TTL.
	 */
	private static final int OFFER_TICKS = 200;
	/**
	 * The {@code swing} clip runs 0.31s; the wreath leaves her hand a few ticks into it rather than on
	 * the first one, so it goes over on the arm's way out instead of teleporting off a gesture that has
	 * not begun. Same lead {@code FairyFeedTask} uses for the dish it pays back.
	 */
	private static final int REACH_AHEAD_TICKS = 3;

	private long reachedAt = -1;

	public FairyGarlandTask() {
		super(Map.of(GLBrains.MEM_GARLAND.get(), MemoryStatus.VALUE_PRESENT), OFFER_TICKS, OFFER_TICKS);
	}

	@Override
	protected boolean checkExtraStartConditions(ServerLevel level, PlainFairyEntity entity) {
		return entity.hasGarland();
	}

	@Override
	protected void start(ServerLevel level, PlainFairyEntity entity, long gameTime) {
		reachedAt = -1;
		// she carries the wreath over rather than conjuring it at the player, so the hand says what she
		// is about to do. Vanilla equipment sync carries it to the client, which is what the held-item
		// layer draws - the same hand-off FairyFeedTask uses for the dish.
		entity.setItemInHand(InteractionHand.MAIN_HAND, GLItems.FAIRY_GARLAND_HAT.asStack());
	}

	@Override
	protected boolean canStillUse(ServerLevel level, PlainFairyEntity entity, long gameTime) {
		if (!entity.hasGarland()) return false;
		Player player = BrainUtils.getMemory(entity, GLBrains.MEM_GARLAND.get());
		if (player == null || !player.isAlive()) return false;
		if (entity.distanceTo(player) > GIVE_UP_RANGE) return false;
		return player.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
	}

	@Override
	protected void tick(ServerLevel level, PlainFairyEntity entity, long gameTime) {
		if (!(BrainUtils.getMemory(entity, GLBrains.MEM_GARLAND.get()) instanceof ServerPlayer sp)) return;
		BrainUtils.setMemory(entity, MemoryModuleType.LOOK_TARGET, new EntityTracker(sp, true));
		if (entity.distanceTo(sp) > REACH) {
			// re-issued every tick, so a random stroll cannot walk her off mid-offer
			reachedAt = -1;
			entity.getBrain().setMemory(MemoryModuleType.WALK_TARGET,
					new WalkTarget(new EntityTracker(sp, false), 1f, 2));
			return;
		}
		if (reachedAt < 0) {
			reachedAt = gameTime;
			BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET);
			YoukaiAnim.USE_MAINHAND.play(entity);
			return;
		}
		if (gameTime - reachedAt < REACH_AHEAD_TICKS) return;
		// re-checked here as well as in canStillUse: the slot can be filled mid-tick
		if (!sp.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) return;
		entity.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		sp.setItemSlot(EquipmentSlot.HEAD, GLItems.FAIRY_GARLAND_HAT.asStack());
		entity.setGarland(false);
		entity.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1f, 1.2f);
		BrainUtils.clearMemory(entity, GLBrains.MEM_GARLAND.get());
	}

	@Override
	protected void stop(ServerLevel level, PlainFairyEntity entity, long gameTime) {
		reachedAt = -1;
		entity.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		BrainUtils.clearMemory(entity, GLBrains.MEM_GARLAND.get());
		BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET);
	}

}
