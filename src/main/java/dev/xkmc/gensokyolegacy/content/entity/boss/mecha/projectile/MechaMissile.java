package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaExplosion;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/** A homing missile from the mecha's fan. It leaves an instant-damage cloud only in phase 3. */
public class MechaMissile extends ThrowableProjectile implements GeoEntity {

	public static final float HOMING_SPEED = 0.6f, STRAIGHT_SPEED = 1.2f;
	private static final int LIFE = 100, SELF_HURT_DELAY = 40;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private @Nullable UUID targetId;
	private int life = LIFE;
	private boolean cloud, exploding;

	public MechaMissile(EntityType<? extends MechaMissile> type, Level level) {
		super(type, level);
	}

	public MechaMissile(Level level, LivingEntity shooter) {
		this(GLEntities.MECHA_MISSILE.get(), shooter, level);
	}

	public MechaMissile(EntityType<? extends MechaMissile> type, LivingEntity shooter, Level level) {
		super(type, shooter, level);
	}

	public void launch(LivingEntity shooter, @Nullable LivingEntity target, Vec3 origin, Vec3 dir,
					   float speed, boolean cloud) {
		setOwner(shooter);
		targetId = target == null ? null : target.getUUID();
		this.cloud = cloud;
		setPos(origin);
		setDeltaMovement(dir.normalize().scale(speed));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		// no client-side state: the projectile is fully predicted by its motion
	}

	@Override
	protected double getDefaultGravity() {
		return 0;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Nullable
	private LivingEntity target() {
		if (targetId == null || !(level() instanceof ServerLevel server)) return null;
		Entity e = server.getEntity(targetId);
		return e instanceof LivingEntity le && le.isAlive() ? le : null;
	}

	@Override
	public void tick() {
		LivingEntity target = target();
		if (target != null && !isRemoved()) {
			Vec3 v = getDeltaMovement();
			Vec3 want = target.getEyePosition().subtract(position()).normalize().scale(Math.max(v.length(), 0.5));
			setDeltaMovement(v.lerp(want, 0.08));
		}
		super.tick();
		if (level().isClientSide() || isRemoved()) return;
		if (--life <= 0) explode(null);
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		if (result.getEntity() == getOwner()) return;
		explode(null);
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		explode(null);
	}

	/** A missile can be shot or swatted out of the air; the hit detonates it like any impact. */
	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (level().isClientSide() || isRemoved() || exploding) return false;
		explode(source.getEntity());
		return true;
	}

	/** Pickable so player attacks and arrows can target it; projectiles still fly through each other. */
	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	protected boolean canHitEntity(Entity target) {
		return super.canHitEntity(target) && !(target instanceof Projectile);
	}

	private void explode(@Nullable Entity attacker) {
		if (exploding || isRemoved()) return;
		exploding = true;
		Entity owner = getOwner();
		boolean mature = tickCount >= SELF_HURT_DELAY;
		Vec3 pos = position();
		boolean withCloud = cloud;
		discard();
		MechaExplosion.explodeMissile(level(), pos, owner, attacker, 2, mature);
		if (withCloud) spawnCloud(owner, pos);
	}

	private void spawnCloud(@Nullable Entity owner, Vec3 pos) {
		var effect = new AreaEffectCloud(level(), pos.x, pos.y, pos.z);
		effect.setOwner(owner instanceof LivingEntity le ? le : null);
		effect.setRadius(2.5f);
		effect.setDuration(200);
		effect.setParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF5555));
		effect.addEffect(new MobEffectInstance(MobEffects.HARM, 1, 0));
		level().addFreshEntity(effect);
	}

}
