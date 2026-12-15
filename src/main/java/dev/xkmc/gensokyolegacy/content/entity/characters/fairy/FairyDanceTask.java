package dev.xkmc.gensokyolegacy.content.entity.characters.fairy;

import dev.xkmc.gensokyolegacy.content.entity.youkai.impl.YoukaiFlags;
import dev.xkmc.gensokyolegacy.init.registrate.GLBrains;
import dev.xkmc.gensokyolegacy.util.BrainUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.player.Player;

import java.util.Map;

/**
 * Dances while the player in {@link GLBrains#MEM_DANCE} is playing the toy trumpet. That memory is what
 * puts her in {@link GLBrains#DANCE}, an activity of her own so the stroll and the follow task cannot walk
 * her off mid-phrase; this task then only stands her still, faces her at the player, and raises the synced
 * {@link YoukaiFlags#DANCING} flag the renderer reads for the clip.
 *
 * @see "doc/design/youkai/dance.md"
 */
public class FairyDanceTask extends Behavior<FairyEntity> {

	/**
	 * How far the music reaches, the same eight blocks the trumpet itself attracts within.
	 */
	private static final double RANGE = 8.0;

	public FairyDanceTask() {
		super(Map.of(GLBrains.MEM_DANCE.get(), MemoryStatus.VALUE_PRESENT), 400, 400);
	}

	@Override
	protected void start(ServerLevel level, FairyEntity entity, long gameTime) {
		entity.setFlag(YoukaiFlags.DANCING, true);
		holdStill(entity);
		facePlayer(entity);
	}

	@Override
	protected boolean canStillUse(ServerLevel level, FairyEntity entity, long gameTime) {
		Player player = BrainUtils.getMemory(entity, GLBrains.MEM_DANCE.get());
		return player != null && player.isAlive() && entity.distanceTo(player) <= RANGE;
	}

	@Override
	protected void tick(ServerLevel level, FairyEntity entity, long gameTime) {
		holdStill(entity);
		facePlayer(entity);
	}

	@Override
	protected void stop(ServerLevel level, FairyEntity entity, long gameTime) {
		entity.setFlag(YoukaiFlags.DANCING, false);
		BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET);
	}

	/**
	 * Kills the horizontal drift rather than the whole velocity: her hover owns the vertical axis, and the
	 * walk target is cleared as well as the navigation stopped, or a stale target walks her off next tick.
	 */
	private static void holdStill(FairyEntity entity) {
		var v = entity.getDeltaMovement();
		entity.setDeltaMovement(0.0, v.y, 0.0);
		entity.getNavigation().stop();
		entity.navCtrl.stopMoving();
		BrainUtils.clearMemory(entity, MemoryModuleType.WALK_TARGET);
	}

	private static void facePlayer(FairyEntity entity) {
		Player player = BrainUtils.getMemory(entity, GLBrains.MEM_DANCE.get());
		if (player != null)
			BrainUtils.setMemory(entity, MemoryModuleType.LOOK_TARGET, new EntityTracker(player, true));
	}

}
