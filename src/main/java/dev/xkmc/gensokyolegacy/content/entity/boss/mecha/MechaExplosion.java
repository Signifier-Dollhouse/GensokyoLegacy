package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaLandmine;
import dev.xkmc.l2library.content.explosion.BaseExplosion;
import dev.xkmc.l2library.content.explosion.BaseExplosionContext;
import dev.xkmc.l2library.content.explosion.ExplosionHandler;
import dev.xkmc.l2library.content.explosion.ModExplosionContext;
import dev.xkmc.l2library.content.explosion.ParticleExplosionContext;
import dev.xkmc.l2library.content.explosion.VanillaExplosionContext;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The two blast flavours used by the mecha's kit. */
public final class MechaExplosion {

	private MechaExplosion() {
	}

	/** Missiles and slams: the projector, its allies and its mines are spared. */
	public static void explodeSparingAllies(Level level, Vec3 pos, @Nullable Entity source, float radius) {
		explode(level, pos, source, radius, null, false);
	}

	/** Landmines have no owner and no ally filter: everyone in range is hurt, other mines included. */
	public static void explodeUnowned(Level level, Vec3 pos, float radius) {
		explode(level, pos, null, radius, level.damageSources().explosion(null, null), true);
	}

	public static void explode(Level level, Vec3 pos, @Nullable Entity source, float radius,
							   @Nullable DamageSource damage, boolean triggerMines) {
		if (level.isClientSide()) return;
		if (damage == null) damage = level.damageSources().explosion(source, source);
		var base = new BaseExplosionContext(level, pos.x, pos.y, pos.z, radius);
		var vanilla = new VanillaExplosionContext(source, damage, null, false, Explosion.BlockInteraction.KEEP);
		ModExplosionContext mod = entity -> {
			if (entity instanceof MechaLandmine) return triggerMines;
			if (entity == source || !(entity instanceof LivingEntity)) return false;
			if (source instanceof LivingEntity le && (entity.isAlliedTo(le) || le.isAlliedTo(entity))) return false;
			return true;
		};
		ExplosionHandler.explode(new BaseExplosion(base, vanilla, mod, ParticleExplosionContext.of(radius)));
	}

}
