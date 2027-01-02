package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.impl.*;
import dev.xkmc.gensokyolegacy.content.entity.foundation.DamageClampEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiFeatureSet;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.l2serial.serialization.SerialClass.SerialField;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Nitori's three-phase mecha: the serialized state, synced accessors and the vanilla overrides
 * that delegate to the impl facets — phases/stun/hurt, movement, combat and rig.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
@SerialClass
public class MechaBotEntity extends DamageClampEntity
		implements MechaBotHurt, MechaBotMovement, MechaBotCombat, MechaBotRig {

	private static final YoukaiFeatureSet FEATURES = YoukaiFeatureSet.builder()
			.markBoss().limit(10).dynamicReduction(40).maxSpeed(2)
			.build();

	public static final EntityDataAccessor<Byte> DATA_PHASE =
			SynchedEntityData.defineId(MechaBotEntity.class, EntityDataSerializers.BYTE);
	public static final EntityDataAccessor<Byte> DATA_MOVE =
			SynchedEntityData.defineId(MechaBotEntity.class, EntityDataSerializers.BYTE);
	public static final EntityDataAccessor<Byte> DATA_LOOP =
			SynchedEntityData.defineId(MechaBotEntity.class, EntityDataSerializers.BYTE);
	public static final EntityDataAccessor<Byte> DATA_STAGE =
			SynchedEntityData.defineId(MechaBotEntity.class, EntityDataSerializers.BYTE);
	public static final EntityDataAccessor<Integer> DATA_TIMER =
			SynchedEntityData.defineId(MechaBotEntity.class, EntityDataSerializers.INT);
	public static final EntityDataAccessor<Integer> DATA_DURATION =
			SynchedEntityData.defineId(MechaBotEntity.class, EntityDataSerializers.INT);
	public static final EntityDataAccessor<Integer> DATA_COOLDOWN =
			SynchedEntityData.defineId(MechaBotEntity.class, EntityDataSerializers.INT);
	public static final EntityDataAccessor<Integer> DATA_RETREAT =
			SynchedEntityData.defineId(MechaBotEntity.class, EntityDataSerializers.INT);
	public static final EntityDataAccessor<Boolean> DATA_ACT_ENDED =
			SynchedEntityData.defineId(MechaBotEntity.class, EntityDataSerializers.BOOLEAN);

	@SerialField
	private int phase;
	@SerialField
	private int stunTicks;
	@SerialField
	private float explosionSum;
	@SerialField
	public final MechaBotStateMachine state = new MechaBotStateMachine(this);

	private final Set<UUID> hitSet = new HashSet<>();
	private final Set<UUID> dashTouches = new HashSet<>();
	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
	private final MechaBotMoveState moveState = new MechaBotMoveState();
	private boolean needsAttributeSync = true;
	private boolean tookOff;
	private long holdUntil;
	private byte stopEvent;

	public MechaBotEntity(EntityType<? extends MechaBotEntity> type, Level level) {
		super(type, level);
		setNoGravity(true);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 300)
				.add(Attributes.ARMOR, MechaBotHurt.BASE_ARMOR)
				.add(Attributes.ARMOR_TOUGHNESS, MechaBotHurt.BASE_TOUGHNESS)
				.add(Attributes.ATTACK_DAMAGE, MechaConst.ATTACK_DAMAGE)
				.add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.FLYING_SPEED, 0.4)
				.add(Attributes.FOLLOW_RANGE, 64)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
	}

	@Override
	public YoukaiFeatureSet getFeatures() {
		return FEATURES;
	}

	@Override
	public SynchedEntityData entityData() {
		return entityData;
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_PHASE, (byte) 0);
		this.entityData.define(DATA_MOVE, (byte) 0);
		this.entityData.define(DATA_LOOP, (byte) 0);
		this.entityData.define(DATA_STAGE, (byte) 0);
		this.entityData.define(DATA_TIMER, 0);
		this.entityData.define(DATA_DURATION, 0);
		this.entityData.define(DATA_COOLDOWN, 0);
		this.entityData.define(DATA_RETREAT, 0);
		this.entityData.define(DATA_ACT_ENDED, false);
	}

	// state accessors used by the impl facets

	public int phase() {
		return phase;
	}

	public void updatePhase(int phase) {
		this.phase = phase;
	}

	public int stunTicks() {
		return stunTicks;
	}

	public void setStunTicks(int stunTicks) {
		this.stunTicks = stunTicks;
	}

	public float explosionSum() {
		return explosionSum;
	}

	public void setExplosionSum(float explosionSum) {
		this.explosionSum = explosionSum;
	}

	public boolean needsAttributeSync() {
		return needsAttributeSync;
	}

	public void setNeedsAttributeSync(boolean needsAttributeSync) {
		this.needsAttributeSync = needsAttributeSync;
	}

	public boolean tookOff() {
		return tookOff;
	}

	public void setTookOff(boolean tookOff) {
		this.tookOff = tookOff;
	}

	public long holdUntil() {
		return holdUntil;
	}

	public byte stopEvent() {
		return stopEvent;
	}

	public void setHold(long until, byte event) {
		holdUntil = until;
		stopEvent = event;
	}

	public MechaBotMoveState moveState() {
		return moveState;
	}

	public Set<UUID> meleeHits() {
		return hitSet;
	}

	public Set<UUID> dashTouches() {
		return dashTouches;
	}

	public AnimatableInstanceCache animCache() {
		return geoCache;
	}

	// vanilla overrides

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide() || isRemoved()) return;
		tickPhase();
		tickRig();
		setBossBarVisible(getTarget() != null);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide() || !isAlive()) return;
		tickTargeting();
		state.tick();
		moveForState();
		syncDebug();
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		// 1.20.1 has no damage containers: scale the incoming amount at the hurt entry instead.
		if (forcefieldActive() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
			amount *= MechaConst.FORCEFIELD_DAMAGE_MULT;
		return super.hurt(source, amount);
	}

	@Override
	protected void actuallyHurt(DamageSource source, float amount) {
		beforeHurt(source, amount);
		super.actuallyHurt(source, amount);
		afterHurt();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.IRON_GOLEM_HURT;
	}

	@Override
	public void die(DamageSource source) {
		onDeath();
		super.die(source);
	}

	@Override
	public void knockback(double strength, double x, double z) {
		if (forcefieldActive()) return;
		super.knockback(strength, x, z);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		onLoaded();
	}

	@Override
	public boolean shouldDiscardFriction() {
		return discardsFriction();
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (handleRigEvent(id)) return;
		super.handleEntityEvent(id);
	}

}
