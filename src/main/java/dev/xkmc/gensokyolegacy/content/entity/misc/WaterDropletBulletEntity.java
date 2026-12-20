package dev.xkmc.gensokyolegacy.content.entity.misc;

import dev.xkmc.danmakuapi.content.entity.ItemBulletEntity;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The droplet danmaku, leaving a wake of falling water drops. The trail lives in the bullet's own tick rather
 * than in a renderer or a client scan: every client already ticks the entity, and the server's
 * {@code addParticle} is a no-op, so one code path serves both sides.
 */
@SerialClass
public class WaterDropletBulletEntity extends ItemBulletEntity {

	/**
	 * Drops scattered along the segment the droplet crossed this tick. The bullet covers several blocks a tick,
	 * so one drop at its current position would leave a dotted line several blocks apart.
	 */
	private static final int TRAIL_STEPS = 3;

	public WaterDropletBulletEntity(EntityType<? extends ItemBulletEntity> pEntityType, Level pLevel) {
		super(pEntityType, pLevel);
	}

	public WaterDropletBulletEntity(EntityType<? extends ItemBulletEntity> pEntityType, LivingEntity pShooter, Level pLevel) {
		super(pEntityType, pShooter, pLevel);
	}

	@Override
	public void tick() {
		super.tick();
		Vec3 to = position().add(0, getBbHeight() / 2, 0);
		Vec3 move = getDeltaMovement();
		for (int i = 1; i <= TRAIL_STEPS; i++) {
			Vec3 pos = to.subtract(move.scale((double) i / (TRAIL_STEPS + 1)));
			level().addParticle(ParticleTypes.FALLING_WATER, pos.x, pos.y, pos.z, 0, 0, 0);
		}
	}

}
