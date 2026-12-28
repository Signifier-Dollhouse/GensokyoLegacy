package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

import dev.xkmc.danmakuapi.content.entity.ItemBulletEntity;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine.Move;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaBotStateMachine.Stage;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaLandmine;
import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile.MechaMissile;
import dev.xkmc.gensokyolegacy.content.entity.foundation.DamageClampEntity;
import dev.xkmc.gensokyolegacy.content.entity.youkai.YoukaiFeatureSet;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Nitori's three-phase mecha: a hovering gunship, then a faster one with a forcefield dash, then a
 * ground walker with a permanent shield. Damage, phases and move timing all live here and in
 * {@link MechaBotStateMachine}; the rig is a plain {@link GeoEntity}, not a youkai dialog rig.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
@SerialClass
public class MechaBotEntity extends DamageClampEntity implements GeoEntity {

	private static final ResourceLocation PHASE_ARMOR = GensokyoLegacy.loc("mecha_phase_armor");
	private static final ResourceLocation PHASE_TOUGHNESS = GensokyoLegacy.loc("mecha_phase_toughness");

	private static final float BASE_ARMOR = 20, BASE_TOUGHNESS = 12;
	private static final double HOVER_SPEED = 0.12, WALK_SPEED = 0.18, STOP_APPROACH = 3.5;
	private static final double HOVER_SCAN = 16;
	private static final double LAND_RANGE = 5, FLY_RANGE = 7;
	private static final double MELEE_MIN = 3.5, MELEE_MID = 3.7, MELEE_MAX = 4;
	private static final double RANGED_MIN = 11, RANGED_MID = 12, RANGED_MAX = 13;
	private static final double HOVER_MIN_P1 = 3, HOVER_MID_P1 = 4, HOVER_MAX_P1 = 5;
	private static final double HOVER_MIN_P2 = 2, HOVER_MID_P2 = 2.5, HOVER_MAX_P2 = 3;

	private static final YoukaiFeatureSet FEATURES = YoukaiFeatureSet.builder()
			.markBoss().limit(10).dynamicReduction(40).maxSpeed(2)
			.build();

	public enum Loop {
		HOVER, WALK, STRAFE_LEFT, STRAFE_RIGHT, RETREAT, IDLE
	}

	private enum KeepMode {
		NONE, APPROACH, RETREAT
	}

	private enum HeightMode {
		HOLD, RISE, FALL
	}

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

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation HOVER = RawAnimation.begin().thenLoop("fly_front");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation STRAFE_LEFT = RawAnimation.begin().thenLoop("fly_left");
	private static final RawAnimation STRAFE_RIGHT = RawAnimation.begin().thenLoop("fly_right");
	private static final RawAnimation RETREAT = RawAnimation.begin().thenLoop("fly_back");
	private static final RawAnimation DASH_LOOP = RawAnimation.begin().thenLoop("fly_front");
	private static final RawAnimation STUN_LOOP = RawAnimation.begin().thenLoop("wrong");
	public static final String MAIN_CONTROLLER = "main";
	public static final String ONE_SHOT_CONTROLLER = "one_shot";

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
	private @Nullable Vec3 dashDir;
	private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
	private boolean needsAttributeSync = true;
	private KeepMode keepMode = KeepMode.NONE;
	private HeightMode heightMode = HeightMode.HOLD;
	private boolean landMode;
	private int retreatTicks, retreatTotal;
	private double hoverBase, slamFallSpeed;
	private int slamPause;
	private long holdUntil;
	private boolean tookOff;

	public MechaBotEntity(EntityType<? extends MechaBotEntity> type, Level level) {
		super(type, level);
		setNoGravity(true);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 300)
				.add(Attributes.ARMOR, BASE_ARMOR)
				.add(Attributes.ARMOR_TOUGHNESS, BASE_TOUGHNESS)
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
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_PHASE, (byte) 0);
		builder.define(DATA_MOVE, (byte) 0);
		builder.define(DATA_LOOP, (byte) 0);
		builder.define(DATA_STAGE, (byte) 0);
		builder.define(DATA_TIMER, 0);
		builder.define(DATA_DURATION, 0);
		builder.define(DATA_COOLDOWN, 0);
		builder.define(DATA_RETREAT, 0);
		builder.define(DATA_ACT_ENDED, false);
	}

	public int phase() {
		return phase;
	}

	/** The phase the client is allowed to see; the model picks its texture from this. */
	public int syncedPhase() {
		return Math.min(entityData.get(DATA_PHASE), 2);
	}

	public boolean isStunned() {
		return stunTicks > 0;
	}

	public int stunTicks() {
		return stunTicks;
	}

	public boolean forcefieldActive() {
		return phase >= 2 || state.move() == Move.DASH;
	}

	public int moveCooldown() {
		return switch (phase) {
			case 1 -> MechaConst.COOLDOWN_P2;
			case 2 -> MechaConst.COOLDOWN_P3;
			default -> MechaConst.COOLDOWN_P1;
		};
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide() || isRemoved()) return;
		syncPhase();
		if (needsAttributeSync) {
			applyPhaseAttributes();
			needsAttributeSync = false;
		}
		if (stunTicks > 0 && --stunTicks == 0) {
			explosionSum = 0;
			applyPhaseAttributes();
			broadcastHeld(MechaBotAnim.STUN_END);
		}
		if (holdUntil > 0 && level().getGameTime() >= holdUntil) {
			holdUntil = 0;
			level().broadcastEntityEvent(this, MechaBotAnim.STOP_EVENT);
		}
		if (!tookOff && phase < 2) {
			tookOff = true;
			broadcastHeld(MechaBotAnim.TAKEOFF);
		}
		setBossBarVisible(getTarget() != null);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide() || !isAlive()) return;
		LivingEntity target = getTarget();
		if (target == null || !target.isAlive() || distanceToSqr(target) > 4096) {
			Player nearest = level().getNearestPlayer(this, 64);
			setTarget(nearest != null && !nearest.isCreative() && !nearest.isSpectator() ? nearest : null);
		}
		target = getTarget();
		if (target != null) lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
		state.tick();
		moveForState();
		syncDebug();
	}

	/** FSM fields are server-only; mirror the interesting ones for the debug overlay. */
	private void syncDebug() {
		entityData.set(DATA_STAGE, (byte) state.stage().ordinal());
		entityData.set(DATA_TIMER, state.timer());
		entityData.set(DATA_DURATION, state.duration());
		entityData.set(DATA_COOLDOWN, state.cooldown());
		entityData.set(DATA_RETREAT, retreatTicks);
		entityData.set(DATA_ACT_ENDED, state.actEnded());
	}

	@Override
	protected void actuallyHurt(DamageSource source, float amount) {
		if (phase < 2 && !forcefieldActive() && stunTicks == 0 && source.is(DamageTypeTags.IS_EXPLOSION)) {
			// amount is the raw value at actuallyHurt entry, before armor and forcefield
			explosionSum += amount;
			if (explosionSum >= MechaConst.STUN_TRIGGER) {
				explosionSum = 0;
				stunTicks = MechaConst.STUN_TICKS;
				applyPhaseAttributes();
				broadcastAnim(MechaBotAnim.STUN_START);
			}
		} else if (phase >= 2 && stunTicks > 0) {
			stunTicks = 0;
			applyPhaseAttributes();
			// the start+loop stun chain has to be ended or it keeps owning the bones
			broadcastHeld(MechaBotAnim.STUN_END);
		}
		if (forcefieldActive() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			damageContainers.peek().setNewDamage(amount * MechaConst.FORCEFIELD_DAMAGE_MULT);
		}
		super.actuallyHurt(source, amount);
		// damage taken while stunned must not charge the next stun
		if (isStunned()) explosionSum = 0;
	}

	@Override
	public void die(DamageSource source) {
		broadcastAnim(MechaBotAnim.DEATH);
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
		needsAttributeSync = true;
		entityData.set(DATA_PHASE, (byte) phase);
		tookOff = phase < 2;
	}

	private void syncPhase() {
		float hp = getHealth();
		int next = hp <= 100 ? 2 : hp <= 200 ? 1 : 0;
		if (next > phase) setPhase(next);
	}

	private void setPhase(int next) {
		phase = next;
		entityData.set(DATA_PHASE, (byte) next);
		if (next == 2) {
			stunTicks = 0;
			explosionSum = 0;
		}
		applyPhaseAttributes();
	}

	/** One id-keyed modifier per phase: no stale values survive a reload or a phase change. */
	private void applyPhaseAttributes() {
		var armor = getAttribute(Attributes.ARMOR);
		var tough = getAttribute(Attributes.ARMOR_TOUGHNESS);
		if (armor == null || tough == null) return;
		armor.removeModifier(PHASE_ARMOR);
		tough.removeModifier(PHASE_TOUGHNESS);
		float mult = isStunned() ? MechaConst.STUN_ARMOR_MULT : 1f;
		float targetArmor = (phase == 0 ? 20 : phase == 1 ? 16 : 0) * mult;
		float targetTough = (phase == 0 ? 12 : phase == 1 ? 8 : 0) * mult;
		armor.addPermanentModifier(new AttributeModifier(PHASE_ARMOR,
				targetArmor - BASE_ARMOR, AttributeModifier.Operation.ADD_VALUE));
		tough.addPermanentModifier(new AttributeModifier(PHASE_TOUGHNESS,
				targetTough - BASE_TOUGHNESS, AttributeModifier.Operation.ADD_VALUE));
	}

	public void syncMove() {
		entityData.set(DATA_MOVE, (byte) state.move().ordinal());
	}

	public void setLoop(Loop loop) {
		entityData.set(DATA_LOOP, (byte) loop.ordinal());
	}

	public void clearHits() {
		hitSet.clear();
		dashTouches.clear();
	}

	// movement

	/** Vanilla air friction would shave 9% off every slam/dash tick, so bypass it for those moves. */
	@Override
	public boolean shouldDiscardFriction() {
		return state.move() == Move.SLAM || state.move() == Move.DASH;
	}

	private void moveForState() {
		LivingEntity target = getTarget();
		updateLandMode(target);
		hoverBase = Math.max(groundBelow(), target == null ? Double.NEGATIVE_INFINITY : target.getY());
		if (retreatTicks > 0 && !isStunned()) {
			retreatTicks--;
			retreatFrom(target);
			return;
		}
		state.move().handler.motion(state, this, target);
	}

	/** Hysteresis: close in to land at 5 blocks, take off again once the player is past 7. */
	private void updateLandMode(@Nullable LivingEntity target) {
		if (target == null) {
			landMode = false;
			return;
		}
		double dist = distanceTo(target);
		if (landMode && dist > FLY_RANGE) landMode = false;
		else if (!landMode && dist <= LAND_RANGE) landMode = true;
	}

	/** Called after a swing: back off to restore the range the melee closed. */
	public void retreatAfterMelee(int ticks) {
		retreatTicks = ticks;
		retreatTotal = ticks;
	}

	public boolean isRetreating() {
		return retreatTicks > 0;
	}

	/** True once at least half of the current retreat has elapsed. */
	public boolean retreatHalfway() {
		return retreatTicks > 0 && retreatTicks * 2 <= retreatTotal;
	}

	public void retreatFrom(@Nullable LivingEntity target) {
		if (target == null) {
			hoverStill();
			return;
		}
		Vec3 diff = position().subtract(target.position());
		double flat = Math.max(Math.hypot(diff.x, diff.z), 0.001);
		boolean walking = landMode && onGround() && !isNoGravity();
		double speed = walking ? WALK_SPEED : HOVER_SPEED;
		double dx = diff.x / flat * speed, dz = diff.z / flat * speed;
		if (walking) {
			setDeltaMovement(dx, getDeltaMovement().y, dz);
			setLoop(Loop.WALK);
		} else {
			hoverWith(dx, dz, 0.12);
			setLoop(Loop.RETREAT);
		}
	}

	public void hoverToward(@Nullable Vec3 target) {
		hover(target, HOVER_SPEED, 0.12);
	}

	public void hoverStill() {
		hover(null, 0, 0.12);
	}

	/** Range bands: melee while landed, ranged while flying; retreat past min, advance past max, hold at mid. */
	public void moveIdle(@Nullable LivingEntity target) {
		if (target == null) {
			hover(null, HOVER_SPEED, 0.12);
			setLoop(Loop.HOVER);
			return;
		}
		double dist = distanceTo(target);
		boolean melee = landMode && !isRetreating();
		double min = melee ? MELEE_MIN : RANGED_MIN;
		double mid = melee ? MELEE_MID : RANGED_MID;
		double max = melee ? MELEE_MAX : RANGED_MAX;
		if (dist < min) keepMode = KeepMode.RETREAT;
		else if (dist > max) keepMode = KeepMode.APPROACH;
		else if (keepMode == KeepMode.RETREAT && dist >= mid) keepMode = KeepMode.NONE;
		else if (keepMode == KeepMode.APPROACH && dist <= mid) keepMode = KeepMode.NONE;

		Vec3 diff = target.position().subtract(position());
		double flat = Math.max(Math.hypot(diff.x, diff.z), 0.001);
		double fx = diff.x / flat, fz = diff.z / flat;
		double dirX = 0, dirZ = 0;
		if (keepMode == KeepMode.APPROACH) {
			dirX = fx;
			dirZ = fz;
		} else if (keepMode == KeepMode.RETREAT) {
			dirX = -fx;
			dirZ = -fz;
		}

		if (melee) {
			// land when the ground matches the player's level, else just descend toward it
			if (canLandAt(target)) {
				setNoGravity(false);
				double speed = onGround() ? WALK_SPEED : HOVER_SPEED;
				double dy = onGround() ? 0 : Math.min(getDeltaMovement().y, -0.25);
				setDeltaMovement(dirX * speed, dy, dirZ * speed);
				setLoop(onGround() ? Loop.WALK : Loop.HOVER);
			} else {
				if (!isNoGravity()) broadcastHeld(MechaBotAnim.TAKEOFF);
				setNoGravity(true);
				double dy = Mth.clamp((target.getY() + 1.5 - getY()) * 0.2, -0.25, 0.25);
				setDeltaMovement(dirX * HOVER_SPEED, dy, dirZ * HOVER_SPEED);
				setLoop(keepMode == KeepMode.RETREAT ? Loop.RETREAT : Loop.HOVER);
			}
			return;
		}
		if (!isNoGravity()) broadcastHeld(MechaBotAnim.TAKEOFF);
		hoverWith(dirX * HOVER_SPEED, dirZ * HOVER_SPEED, 0.12);
		setLoop(keepMode == KeepMode.RETREAT ? Loop.RETREAT : Loop.HOVER);
	}

	private double groundBelow() {
		var hit = level().clip(new ClipContext(position(), position().add(0, -HOVER_SCAN, 0),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().y : getY() - HOVER_SCAN;
	}

	private void hover(@Nullable Vec3 target, double speed, double stiffness) {
		double dx = 0, dz = 0;
		if (target != null) {
			Vec3 diff = target.subtract(position());
			double len = Math.hypot(diff.x, diff.z);
			if (len > STOP_APPROACH) {
				dx = diff.x / len * speed;
				dz = diff.z / len * speed;
			}
		}
		hoverWith(dx, dz, stiffness);
	}

	private void hoverWith(double dx, double dz, double stiffness) {
		if (!isNoGravity()) setNoGravity(true);
		double min = phase == 0 ? HOVER_MIN_P1 : HOVER_MIN_P2;
		double mid = phase == 0 ? HOVER_MID_P1 : HOVER_MID_P2;
		double max = phase == 0 ? HOVER_MAX_P1 : HOVER_MAX_P2;
		double y = getY() - hoverBase;
		if (y < min) heightMode = HeightMode.RISE;
		else if (y > max) heightMode = HeightMode.FALL;
		else if (heightMode == HeightMode.RISE && y >= mid) heightMode = HeightMode.HOLD;
		else if (heightMode == HeightMode.FALL && y <= mid) heightMode = HeightMode.HOLD;
		double dy = switch (heightMode) {
			case RISE -> 0.15;
			case FALL -> -0.15;
			default -> Mth.clamp((mid - y) * stiffness, -0.1, 0.1);
		};
		setDeltaMovement(dx, dy, dz);
	}

	/** The ground under the bot has to match the player's level before a landing is committed. */
	public boolean canLandAt(LivingEntity target) {
		return Math.abs(groundBelow() - target.getY()) <= 2;
	}

	/** Approach the target: land when its ground level matches, otherwise only descend toward it. */
	public void approachStep(@Nullable LivingEntity target) {
		if (target == null) {
			hoverStill();
			return;
		}
		Vec3 diff = target.position().subtract(position());
		double flat = Math.max(Math.hypot(diff.x, diff.z), 0.001);
		// within the stopping range the bot keeps its altitude work but no longer closes in
		double dx = flat > STOP_APPROACH ? diff.x / flat * HOVER_SPEED : 0;
		double dz = flat > STOP_APPROACH ? diff.z / flat * HOVER_SPEED : 0;
		if (landMode && canLandAt(target)) {
			setNoGravity(false);
			double dy = onGround() ? 0 : Math.min(getDeltaMovement().y, -0.25);
			setDeltaMovement(dx, dy, dz);
			setLoop(onGround() ? Loop.WALK : Loop.HOVER);
		} else {
			if (!isNoGravity()) broadcastHeld(MechaBotAnim.TAKEOFF);
			setNoGravity(true);
			double dy = Mth.clamp((target.getY() + 1.5 - getY()) * 0.2, -0.25, 0.25);
			setDeltaMovement(dx, dy, dz);
			setLoop(Loop.HOVER);
		}
	}

	/** True once the bot has come down far enough to swing at this target. */
	public boolean meleeReady(LivingEntity target) {
		return Math.abs(getY() - target.getY()) <= 2;
	}

	public void meleeStep(@Nullable LivingEntity target) {
		if (state.stage() == Stage.ACT) {
			if (isNoGravity()) setNoGravity(false);
			setDeltaMovement(0, 0, 0);
			return;
		}
		approachStep(target);
	}

	/** Flat distance at which the slam stops chasing and drops onto the target. */
	public boolean slamDiveRange(LivingEntity target) {
		Vec3 to = target.position().subtract(position());
		return Math.hypot(to.x, to.z) <= MechaConst.SLAM_DIVE_RANGE;
	}

	public void resetSlamDive() {
		slamFallSpeed = 0;
		slamPause = 0;
	}

	public void slamStep(@Nullable LivingEntity target) {
		if (!isNoGravity()) setNoGravity(true);
		grantOverspeed(state.timer() + 2);
		Stage stage = state.stage();
		if (stage != Stage.ACT || target == null) {
			resetSlamDive();
			hover(target == null ? null : target.position(), HOVER_SPEED, 0.12);
			return;
		}
		// pause over the target before dropping, longer in earlier phases
		if (slamDiveRange(target)) {
			int pause = MechaConst.SLAM_PAUSE_TICKS[Math.min(phase, 2)];
			if (slamPause < pause) {
				slamPause++;
				setDeltaMovement(Vec3.ZERO);
				return;
			}
		} else {
			slamPause = 0;
		}
		Vec3 aim = target.position().add(0, MechaConst.SLAM_AIM_HEIGHT, 0).subtract(position());
		double len = Math.max(aim.length(), 0.001);
		Vec3 v = aim.scale(Math.min(MechaConst.SLAM_SPEED, len) / len);
		if (slamDiveRange(target)) {
			slamFallSpeed = slamFallSpeed <= 0 ? MechaConst.SLAM_DIVE_START
					: Math.min(MechaConst.SLAM_DIVE_MAX, slamFallSpeed + MechaConst.SLAM_DIVE_ACCEL);
			v = new Vec3(v.x * MechaConst.SLAM_DIVE_HORIZONTAL, -slamFallSpeed,
					v.z * MechaConst.SLAM_DIVE_HORIZONTAL);
		}
		setDeltaMovement(v);
	}

	public void clearDashDirection() {
		dashDir = null;
	}

	public void dashStep(@Nullable LivingEntity target) {
		grantOverspeed(state.timer() + 2);
		if (state.stage() != Stage.ACT || target == null) {
			approachStep(target);
			return;
		}
		setNoGravity(false);
		if (dashDir == null) {
			Vec3 aim = target.getEyePosition().subtract(getEyePosition());
			double len = Math.max(aim.length(), 0.001);
			dashDir = aim.scale(MechaConst.DASH_SPEED / len);
		}
		breakDashBlocks(dashDir);
		setDeltaMovement(dashDir);
	}

	/** Clear the swept lane ahead of the dash; block explosion resistance above the cap survives. */
	private void breakDashBlocks(Vec3 dir) {
		AABB box = getBoundingBox().expandTowards(dir.scale(1)).inflate(0.05, 0, 0.05);
		int minX = Mth.floor(box.minX), minY = Mth.floor(box.minY), minZ = Mth.floor(box.minZ);
		int maxX = Mth.floor(box.maxX), maxY = Mth.floor(box.maxY), maxZ = Mth.floor(box.maxZ);
		for (int x = minX; x <= maxX; x++) {
			for (int y = minY; y <= maxY; y++) {
				for (int z = minZ; z <= maxZ; z++) {
					BlockPos pos = new BlockPos(x, y, z);
					BlockState state = level().getBlockState(pos);
					if (state.isAir()) continue;
					if (state.getBlock().getExplosionResistance() > MechaConst.DASH_BREAK_RESISTANCE) continue;
					level().destroyBlock(pos, true, this);
				}
			}
		}
	}

	// attacks

	/** Shared melee knockback: strength 3 with a 0.4 upward pop. */
	private static void knockback(LivingEntity target, double x, double z) {
		target.knockback(MechaConst.KNOCKBACK_STRENGTH, x, z);
		Vec3 motion = target.getDeltaMovement();
		target.setDeltaMovement(motion.x, Math.max(motion.y, MechaConst.KNOCKBACK_UP), motion.z);
	}

	/** One shot of a fan. Straight forms throw a danmaku bullet; homing forms launch a missile. */
	public void fireMissile(int index, int count, float spread, float speed, boolean homing, int side) {
		LivingEntity target = getTarget();
		Vec3 dir = target == null ? getLookAngle() : target.getEyePosition().subtract(getEyePosition()).normalize();
		Vec3 origin = getEyePosition();
		if (side != 0) origin = origin.add(new Vec3(-dir.z, 0, dir.x).scale(side * MechaConst.BULLET_SIDE_OFFSET));
		float angle = (index - (count - 1) * 0.5f) * spread * Mth.DEG_TO_RAD;
		Vec3 aim = dir.yRot(angle);
		if (homing && target != null) spawnMissile(aim, origin, target, speed);
		else spawnBullet(aim, origin, homing ? MechaConst.BULLET_SPEED : speed);
	}

	/** Phase 2 sustained fire plays the start clip and two cycles of alternating flashes. */
	public void startSustain() {
		broadcastAnim(MechaBotAnim.MISSILE_P2_SUSTAIN_START);
	}

	/** One shot of the sustained stream, always aimed straight at the player. */
	public void fireSustainShot() {
		LivingEntity target = getTarget();
		Vec3 dir = target == null ? getLookAngle() : target.getEyePosition().subtract(getEyePosition()).normalize();
		spawnBullet(dir, getEyePosition(), MechaConst.BULLET_SPEED);
	}

	public void endSustain() {
		broadcastAnim(MechaBotAnim.MISSILE_P2_SUSTAIN_END);
	}

	private void spawnMissile(Vec3 dir, Vec3 origin, LivingEntity target, float speed) {
		MechaMissile missile = new MechaMissile(level(), this);
		missile.launch(this, target, origin, dir, speed);
		level().addFreshEntity(missile);
	}

	private void spawnBullet(Vec3 dir, Vec3 origin, float speed) {
		ItemBulletEntity bullet = new ItemBulletEntity(GLEntities.MECHA_BULLET.get(), this, level());
		bullet.setItem(GLItems.MECHA_BULLET.asStack());
		bullet.setup(MechaConst.BULLET_DAMAGE, MechaConst.BULLET_LIFE,
				false, false, dir.normalize().scale(speed));
		bullet.moveTo(origin);
		level().addFreshEntity(bullet);
	}

	private int landmineCap() {
		return switch (phase) {
			case 0 -> MechaConst.LANDMINE_CAP_P1;
			case 1 -> MechaConst.LANDMINE_CAP_P2;
			case 2 -> MechaConst.LANDMINE_CAP_P3;
			default -> 0;
		};
	}

	public boolean canThrowLandmine() {
		int cap = landmineCap();
		return cap > 0 && countLandmines() < cap;
	}

	public boolean canThrowLandmineGroup() {
		int cap = landmineCap();
		return cap > 0 && countLandmines() + MechaConst.LANDMINE_GROUP_MIN <= cap;
	}

	public void throwLandmine() {
		if (!canThrowLandmine()) return;
		LivingEntity target = getTarget();
		if (target == null) return;
		Vec3 dir = target.getEyePosition().subtract(getEyePosition()).normalize();
		MechaLandmine mine = new MechaLandmine(level(), this);
		// a shallow arc from in front of the hull: a steep one trips the 32-block auto-blast at once
		mine.launch(this, getEyePosition().add(dir.scale(MechaConst.LANDMINE_BOSS_OFFSET)), dir,
				MechaConst.LANDMINE_BOSS_SPEED, MechaConst.LANDMINE_BOSS_UP);
		level().addFreshEntity(mine);
	}

	/** Scatters a volley around the player: gaussian yaw/pitch and speed variation on the base aim. */
	public void throwLandmineGroup() {
		if (!canThrowLandmineGroup()) return;
		LivingEntity target = getTarget();
		if (target == null) return;
		int room = landmineCap() - countLandmines();
		int count = Math.min(Mth.nextInt(getRandom(),
				MechaConst.LANDMINE_GROUP_MIN, MechaConst.LANDMINE_GROUP_MAX), room);
		Vec3 origin = getEyePosition();
		Vec3 aim = target.getEyePosition().subtract(origin).normalize();
		for (int i = 0; i < count; i++) {
			Vec3 dir = aim
					.yRot((float) (gaussian() * MechaConst.LANDMINE_GROUP_YAW_STD * Mth.DEG_TO_RAD))
					.xRot((float) (gaussian() * MechaConst.LANDMINE_GROUP_PITCH_STD * Mth.DEG_TO_RAD));
			float speed = (float) (MechaConst.LANDMINE_BOSS_SPEED
					* (1 + gaussian() * MechaConst.LANDMINE_GROUP_SPEED_STD));
			MechaLandmine mine = new MechaLandmine(level(), this);
			mine.launch(this, origin.add(dir.scale(MechaConst.LANDMINE_BOSS_OFFSET)), dir,
					Math.max(0.4f, speed), MechaConst.LANDMINE_BOSS_UP);
			level().addFreshEntity(mine);
		}
	}

	private double gaussian() {
		return Mth.clamp(getRandom().nextGaussian(),
				-MechaConst.LANDMINE_GROUP_GAUSS_CLAMP, MechaConst.LANDMINE_GROUP_GAUSS_CLAMP);
	}

	private int countLandmines() {
		return level().getEntities(EntityTypeTest.forClass(MechaLandmine.class),
				getBoundingBox().inflate(64), e -> e.isOwnedBy(this)).size();
	}

	/** Slam is only a ground attack; an airborne player is left to the missiles. */
	public boolean targetOnGround() {
		LivingEntity target = getTarget();
		return target != null && target.onGround();
	}

	public void swing() {
		LivingEntity target = getTarget();
		Vec3 look = target == null ? getLookAngle() : target.position().subtract(position()).normalize();
		float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
		AABB box = getBoundingBox().inflate(MechaConst.MELEE_RANGE);
		for (LivingEntity e : level().getEntities(EntityTypeTest.forClass(LivingEntity.class), box,
				e -> e != this && e.isAlive() && !isAlliedTo(e))) {
			Vec3 to = e.position().subtract(position());
			if (to.length() > MechaConst.MELEE_RANGE || to.normalize().dot(look) < 0) continue;
			e.hurt(damageSources().mobAttack(this), damage);
			knockback(e, -look.x, -look.z);
			hitSet.add(e.getUUID());
		}
	}

	public void slamImpact() {
		if (!onGround()) return;
		MechaExplosion.explode(level(), position(), this, MechaConst.SLAM_RADIUS,
				damageSources().mobAttack(this), false);
		for (LivingEntity e : level().getEntities(EntityTypeTest.forClass(LivingEntity.class),
				getBoundingBox().inflate(MechaConst.SLAM_RADIUS), t -> t != this && t.isAlive() && !isAlliedTo(t))) {
			Vec3 to = e.position().subtract(position());
			if (to.length() > MechaConst.SLAM_RADIUS) continue;
			Vec3 push = new Vec3(-to.x, 0, -to.z).normalize();
			knockback(e, push.x, push.z);
		}
	}

	public void dashHit() {
		float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * MechaConst.DASH_DAMAGE_MULT;
		Vec3 eye = getEyePosition();
		AABB box = getBoundingBox().inflate(MechaConst.DASH_HIT_RANGE);
		Set<UUID> touching = new HashSet<>();
		for (LivingEntity e : level().getEntities(EntityTypeTest.forClass(LivingEntity.class), box,
				e -> e != this && e.isAlive() && !isAlliedTo(e))) {
			Vec3 to = e.getEyePosition().subtract(eye);
			if (to.length() > MechaConst.DASH_HIT_RANGE) continue;
			UUID id = e.getUUID();
			touching.add(id);
			// re-hit only after the target has left the hit zone; a held overlap is one contact
			if (!dashTouches.add(id)) continue;
			e.hurt(damageSources().mobAttack(this), damage);
			Vec3 push = new Vec3(-to.x, 0, -to.z).normalize();
			knockback(e, push.x, push.z);
		}
		dashTouches.retainAll(touching);
	}

	// rig

	public void broadcastAnim(@Nullable MechaBotAnim anim) {
		if (anim == null || level().isClientSide()) return;
		holdUntil = 0;
		level().broadcastEntityEvent(this, anim.event());
	}

	/** Plays a held clip and releases it after its pose, so the loop can take its bones back. */
	public void broadcastHeld(MechaBotAnim anim) {
		if (anim == MechaBotAnim.TAKEOFF && (state.move().isMissile()
				|| state.move() == Move.LANDMINE || state.move() == Move.LANDMINE_GROUP)) return;
		broadcastAnim(anim);
		if (anim.heldTicks() > 0) holdUntil = level().getGameTime() + anim.heldTicks();
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (level().isClientSide()) {
			if (id == MechaBotAnim.STOP_EVENT) {
				stopTriggeredAnim(ONE_SHOT_CONTROLLER, null);
				return;
			}
			MechaBotAnim anim = MechaBotAnim.byEvent(id);
			if (anim != null) {
				var controller = geoCache.getManagerForId(getId()).getAnimationControllers().get(ONE_SHOT_CONTROLLER);
				if (controller != null) {
					controller.transitionLength(anim.transitionTicks()).setAnimationSpeed(anim.speed());
					controller.tryTriggerAnimation(anim.name());
				}
				return;
			}
		}
		super.handleEntityEvent(id);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, MAIN_CONTROLLER, 5, this::mainController));
		var oneShot = new AnimationController<>(this, ONE_SHOT_CONTROLLER, 5,
				e -> e.getController().isPlayingTriggeredAnimation() ? PlayState.CONTINUE : PlayState.STOP) {
			@Override
			protected double adjustTick(double time) {
				if (transitionLength != 0 || !shouldResetTick) return super.adjustTick(time);
				if (animationState == State.RUNNING) {
					shouldResetTick = false;
				} else if (animationState == State.TRANSITIONING && !justStartedTransition && currentAnimation != null) {
					tickOffset += currentAnimation.animation().length() / getAnimationSpeed();
					shouldResetTick = false;
				}
				return super.adjustTick(time);
			}
		};
		for (var anim : MechaBotAnim.values()) {
			String[] clips = anim.clips();
			// GeckoLib would loop the last stage forever if it kept the sheet's loop flag.
			RawAnimation raw = RawAnimation.begin().thenPlay(clips[0]);
			if (anim == MechaBotAnim.MISSILE_P2_SUSTAIN_START) {
				for (int i = 0; i < MechaAnimTiming.SUSTAIN_CYCLES; i++)
					raw.then(clips[1], Animation.LoopType.PLAY_ONCE);
			} else if (clips.length == 2) {
				raw.thenLoop(clips[1]);
			}
			oneShot.triggerableAnim(anim.name(), raw);
		}
		controllers.add(oneShot.receiveTriggeredAnimations());
	}

	private PlayState mainController(AnimationState<MechaBotEntity> event) {
		var moves = Move.values();
		Move move = moves[Math.min(entityData.get(DATA_MOVE), moves.length - 1)];
		if (move == Move.STUN) return event.setAndContinue(STUN_LOOP);
		// the drop and the dash both ride the flight loop; neither has its own attack clip
		if (move == Move.SLAM || move == Move.DASH) return event.setAndContinue(DASH_LOOP);
		var loops = Loop.values();
		Loop loop = loops[Math.min(entityData.get(DATA_LOOP), loops.length - 1)];
		return event.setAndContinue(switch (loop) {
			case WALK -> WALK;
			case STRAFE_LEFT -> STRAFE_LEFT;
			case STRAFE_RIGHT -> STRAFE_RIGHT;
			case RETREAT -> RETREAT;
			case IDLE -> IDLE;
			default -> HOVER;
		});
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return geoCache;
	}

}
