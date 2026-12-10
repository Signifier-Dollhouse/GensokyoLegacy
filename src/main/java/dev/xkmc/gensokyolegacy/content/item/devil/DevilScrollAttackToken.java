package dev.xkmc.gensokyolegacy.content.item.devil;

import dev.xkmc.gensokyolegacy.content.effect.StunEffect;
import dev.xkmc.gensokyolegacy.content.particle.FollowingExplosionOptions;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.util.MaceSmash;
import dev.xkmc.l2core.capability.conditionals.ConditionalToken;
import dev.xkmc.l2core.capability.conditionals.TokenKey;
import dev.xkmc.l2core.init.L2LibReg;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks the targets the scroll's knockback has launched and reacts when one's velocity changes
 * abruptly between ticks.
 *
 * @see "doc/design/item/devils_scroll.md"
 */
@SerialClass
public class DevilScrollAttackToken extends ConditionalToken {

	private static final TokenKey<DevilScrollAttackToken> KEY =
			TokenKey.of(GensokyoLegacy.loc("devils_scroll_attack"));

	private static final double STOP_DOT = 0.3;
	private static final double MIN_SPEED = 1e-4;
	private static final long LIFETIME = 60;

	@SerialField
	private final LinkedHashMap<UUID, Tracker> trackers = new LinkedHashMap<>();
	@SerialField
	private final LinkedHashMap<UUID, Tracker> pending = new LinkedHashMap<>();

	/**
	 * Tracks the latest shove and plays its explosion once per target per tick.
	 */
	public static void track(Player player, LivingEntity target, Vec3 motion) {
		if (!(player.level() instanceof ServerLevel level) || motion.lengthSqr() < MIN_SPEED * MIN_SPEED) return;
		var token = L2LibReg.CONDITIONAL.type().getOrCreate(player)
				.getOrCreateData(KEY, DevilScrollAttackToken::new);
		long now = level.getGameTime();
		UUID id = target.getUUID();
		Tracker previous = token.pending.put(id, Tracker.of(motion, now));
		if (previous == null) previous = token.trackers.get(id);
		if (previous == null || previous.created != now) {
			level.sendParticles(new FollowingExplosionOptions(target.getId()),
					target.getX(), target.getY(0.5), target.getZ(), 1, 0, 0, 0, 0);
		}
	}

	@Override
	public boolean tick(Player player) {
		if (!(player.level() instanceof ServerLevel level)) return true;
		long now = level.getGameTime();
		trackers.putAll(pending);
		pending.clear();
		var itr = trackers.entrySet().iterator();
		while (itr.hasNext()) {
			Map.Entry<UUID, Tracker> entry = itr.next();
			if (!(level.getEntity(entry.getKey()) instanceof LivingEntity target) || !target.isAlive()) {
				itr.remove();
				continue;
			}
			Tracker tracker = entry.getValue();
			if (tracker.expired(now)) {
				itr.remove();
				continue;
			}
			Vec3 motion = target.getDeltaMovement();
			if (tracker.stopped(motion)) {
				if (MaceSmash.at(level, target.position()))
					StunEffect.apply(target, DevilScrollItem.STUN_TICKS);
				itr.remove();
			} else {
				tracker.update(motion);
			}
		}
		return trackers.isEmpty() && pending.isEmpty();
	}

	/**
	 * The motion of the previous tick, compared with the current one; a sudden change removes it.
	 */
	@SerialClass
	public static class Tracker {

		@SerialField
		private Vec3 motion = Vec3.ZERO;
		@SerialField
		private long created = 0;

		static Tracker of(Vec3 motion, long now) {
			Tracker tracker = new Tracker();
			tracker.created = now;
			tracker.motion = motion;
			return tracker;
		}

		boolean expired(long now) {
			return now - created >= LIFETIME;
		}

		boolean stopped(Vec3 current) {
			return current.dot(motion) < STOP_DOT;
		}

		void update(Vec3 current) {
			motion = current;
		}

	}

}
