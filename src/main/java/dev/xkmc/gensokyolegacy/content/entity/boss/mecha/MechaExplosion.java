package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaLandmine;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaMissile;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** The blast flavours used by the mecha's kit, with an entity filter instead of damaging everyone. */
public final class MechaExplosion {

	private MechaExplosion() {
	}

	/** Landmines have no owner and no ally filter: everyone in range is hurt, other mines included. */
	public static void explodeUnowned(Level level, Vec3 pos, float radius) {
		explode(level, pos, null, radius, level.damageSources().explosion(null, null),
				entity -> entity instanceof MechaLandmine || entity instanceof LivingEntity);
	}

	public static void explode(Level level, Vec3 pos, @Nullable Entity source, float radius,
							   @Nullable DamageSource damage, boolean triggerMines) {
		explode(level, pos, source, radius, damage,
				entity -> {
					if (entity instanceof MechaLandmine) return triggerMines;
					if (entity == source || !(entity instanceof LivingEntity)) return false;
					return source == null || !(entity.isAlliedTo(source) || source.isAlliedTo(entity));
				});
	}

	/**
	 * Missile blast. {@code attacker} is whoever shot it down, spared along with the owner and
	 * allies unless the missile has flown for two seconds and may hurt the owner too. A
	 * player-caused blast chains into other missiles, and those chain blasts inherit the same flag.
	 */
	public static void explodeMissile(Level level, Vec3 pos, @Nullable Entity owner, @Nullable Entity attacker,
									  float radius, boolean mature, boolean playerKill) {
		Entity source = attacker != null ? attacker : owner;
		// both direct and causing entity are the shooter, so player kills count as player-caused
		DamageSource damage = level.damageSources().explosion(source, source);
		explode(level, pos, source, radius, damage,
				entity -> {
					if (entity == attacker && entity != owner) return false;
					if (entity instanceof MechaMissile) return playerKill;
					if (entity instanceof MechaLandmine) return false;
					if (!(entity instanceof LivingEntity)) return false;
					if (owner != null && entity == owner) return mature;
					if (owner != null && (entity.isAlliedTo(owner) || owner.isAlliedTo(entity))) return false;
					return true;
				});
	}

	private static void explode(Level level, Vec3 pos, @Nullable Entity source, float radius,
								@Nullable DamageSource damage, Predicate<Entity> filter) {
		if (level.isClientSide()) return;
		if (damage == null) damage = level.damageSources().explosion(source, source);
		level.gameEvent(source, GameEvent.EXPLODE, pos);
		double reach = radius * MechaConst.EXPLOSION_REACH_MULT;
		AABB box = new AABB(pos.x - reach - 1, pos.y - reach - 1, pos.z - reach - 1,
				pos.x + reach + 1, pos.y + reach + 1, pos.z + reach + 1);
		Map<Player, Vec3> hits = new HashMap<>();
		for (Entity entity : level.getEntities((Entity) null, box)) {
			if (!filter.test(entity)) continue;
			double dist = Math.sqrt(entity.distanceToSqr(pos)) / reach;
			if (dist > 1.0) continue;
			Vec3 dir = new Vec3(entity.getX() - pos.x,
					(entity instanceof PrimedTnt ? entity.getY() : entity.getEyeY()) - pos.y,
					entity.getZ() - pos.z);
			double len = dir.length();
			if (len == 0) continue;
			dir = dir.scale(1.0 / len);
			double exposure = (1.0 - dist) * Explosion.getSeenPercent(pos, entity);
			float amount = (float) ((exposure * exposure + exposure) / 2.0
					* MechaConst.EXPLOSION_DAMAGE_SCALE * reach + MechaConst.EXPLOSION_DAMAGE_BASE);
			entity.hurt(damage, amount);
			Vec3 knock = dir.scale(exposure);
			if (entity instanceof LivingEntity living) {
				knock = knock.scale(1.0 - living.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE));
			}
			entity.setDeltaMovement(entity.getDeltaMovement().add(knock));
			if (entity instanceof Player player && !player.isSpectator()
					&& (!player.isCreative() || !player.getAbilities().flying)) {
				hits.put(player, knock);
			}
			entity.onExplosionHit(source);
		}
		ParticleOptions small = radius < 2 ? ParticleTypes.EXPLOSION : ParticleTypes.EXPLOSION_EMITTER;
		for (Player player : level.players()) {
			if (player instanceof ServerPlayer server && server.distanceToSqr(pos.x, pos.y, pos.z) < 4096.0) {
				server.connection.send(new ClientboundExplodePacket(pos.x, pos.y, pos.z, radius, List.of(),
						hits.get(server), Explosion.BlockInteraction.KEEP, small,
						ParticleTypes.EXPLOSION_EMITTER, SoundEvents.GENERIC_EXPLODE));
			}
		}
	}

}
