package dev.xkmc.gensokyolegacy.content.entity.broom;

import dev.xkmc.fastprojectileapi.entity.SimplifiedEntity;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.mixin.accessors.LivingEntityJumpingAccessor;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A rideable magic broom: a free-flight vehicle steered by its rider. The rider's yaw and
 * pitch are mirrored onto the entity every tick, so looking around aims the broom and nothing
 * else rotates it; the vanilla movement keys cover the flight axes. The entity is only a
 * stand-in for the item, discarded on the server the tick a rider stops holding one
 * ({@link BroomItem} is what creates it).
 */
public class BroomEntity extends SimplifiedEntity implements GeoEntity {

	/**
	 * Seat offset in blocks: on top of the shaft (model y ~11) and a little ahead of the
	 * midpoint, so the bristle bundle trails behind the rider. Rotated by the entity yaw
	 * only.
	 */
	private static final double SEAT_UP = 0.7;
	private static final double SEAT_FORWARD = 0.4;

	/**
	 * A Multi Fakkero in the rider's other hand adds thrust on top of the keys for a
	 * while. A timer rather than a decaying force, so the client, which owns the
	 * flight model, is the only side counting it down and the two cannot disagree.
	 */
	@Nullable
	private Boost boost;

	private record Boost(float power, int ticks) {
	}

	/**
	 * Per-tick speed gain at full input, in blocks per tick squared.
	 */
	private static final double THRUST = 0.05;
	private static final double STRAFE = 0.04;
	private static final double LIFT = 0.05;
	/**
	 * Multiplier on the whole input vector when it pushes against the motion it is
	 * applied to. Braking that is no stronger than accelerating makes a broom coming
	 * at you take as long to turn around as it did to speed up, which is where the
	 * "mushy" feel came from.
	 */
	private static final double BRAKE = 2;
	/**
	 * Speed caps; 1.0 b/t is 20 blocks per second, about a sprinting horse.
	 */
	private static final double MAX_SPEED = 1.0;
	private static final double MAX_RISE = 0.8;
	/**
	 * Speed retained per tick once the rider lets go of the keys, per axis of the
	 * rider's horizontal facing — see {@link #coast()} for why it is split. Low along
	 * the facing so a released key glides, high across it so an uncorrected facing
	 * bleeds off instead of sliding sideways forever.
	 */
	private static final double COAST_FWD = 0.95;
	private static final double COAST_SIDE = 0.7;

	/**
	 * Ticks the rider must be seated before the client may ask to dismount: a held button
	 * keeps sending uses until the mount reaches the client.
	 */
	private static final int READY_TICKS = 10;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("broom_idle");

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	private int riddenTicks;

	public BroomEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	@Override
	public void tick() {
		baseTick();
		Player rider = getRider();
		if (rider == null || !holdsBroom(rider)) {
			// the client may tick the broom before the passenger packet lands; only the
			// server has the authoritative rider, so only it may remove the entity
			if (!level().isClientSide) discard();
			return;
		}
		if (riddenTicks < READY_TICKS) riddenTicks++;
		// A rider is not falling: vanilla bills fall damage off downward distance gained
		// without ground, and this drops at MAX_RISE a tick, so it is zeroed rather than clamped.
		rider.resetFallDistance();
		// Position is client-authoritative, as on Boat/Minecart: the riding client runs
		// the flight model and the server just applies it. Orientation is the renderer's job.
		if (!level().isClientSide || !isControlledByLocalInstance()) {
			setDeltaMovement(Vec3.ZERO);
			return;
		}
		// keep the entity's own facing in step anyway, so the hitbox and any vanilla
		// yaw-dependent logic (e.g. seat placement) still line up with the model
		setYRot(rider.getYRot());
		setXRot(rider.getXRot());
		setDeltaMovement(thrust(rider));
		move(MoverType.SELF, getDeltaMovement());
	}

	@Override
	public boolean isNoGravity() {
		// a broom holds altitude on its own; only LIFT moves it vertically
		return true;
	}

	/**
	 * Accelerates along the rider's view, then caps the result per axis group. Input aimed
	 * against the current motion is boosted by {@link #BRAKE}; no keys held coasts down.
	 */
	private Vec3 thrust(Player rider) {
		// vanilla riding input: zza is forward/back, xxa is left/right, and jump and shift
		// are live for a passenger. Sneak normally dismounts, which PlayerMixin opts out.
		double ahead = rider.zza;
		double aside = rider.xxa;
		double up = (isJumping(rider) ? 1 : 0) - (rider.isShiftKeyDown() ? 1 : 0);
		// A boost acts as if the forward key were held, so it still needs to be cancelled
		// by actually pushing back — otherwise a rider could never slow down while it ran.
		if (boost != null && ahead < 0) boost = null;
		float power = boostPower();
		if (power > 0) ahead = Math.max(ahead, 0) + power;
		if (ahead == 0 && aside == 0 && up == 0) return coast();
		Vec3 motion = getDeltaMovement();
		Vec3 push = getLookAngle().scale(ahead * THRUST)
				.add(Vec3.directionFromRotation(0, getYRot() - 90).scale(aside * STRAFE))
				.add(0, up * LIFT, 0);
		// pushing into the current motion, i.e. braking or reversing: bite harder,
		// so turning the broom around does not take as long as winding it up
		if (push.dot(motion) < 0) push = push.scale(BRAKE);
		motion = motion.add(push);
		double flat = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
		// a boosted broom is allowed past the normal cap, or the extra thrust would only
		// buy it the first few ticks before friction pinned it at the usual ceiling
		double cap = MAX_SPEED * Math.max(1.0F, power);
		if (flat > cap) {
			double shrink = cap / flat;
			motion = new Vec3(motion.x * shrink, motion.y, motion.z * shrink);
		}
		return motion.with(Direction.Axis.Y, Mth.clamp(motion.y, -MAX_RISE, MAX_RISE));
	}

	/**
	 * The boost's share of the forward input, or 0 when there is none left.
	 */
	private float boostPower() {
		if (boost == null) return 0;
		if (boost.ticks <= 1) {
			boost = null;
			return 0;
		}
		boost = new Boost(boost.power, boost.ticks - 1);
		return boost.power;
	}

	/**
	 * Adds thrust for {@code ticks} ticks. Sent by the server on the hakkero's behalf and
	 * applied here on the client, which is where the flight model actually runs.
	 */
	public void boost(float power, int ticks) {
		Boost next = new Boost(power, ticks);
		// a fresh, stronger kick replaces a weaker one still running
		boost = boost == null || boost.power <= power ? next : boost;
	}

	/**
	 * Idle decay, split along and across the rider's horizontal facing: the motion
	 * is projected onto the facing, the parallel part scaled by {@link #COAST_FWD} and
	 * the rest — the perpendicular part, which is also where pure climb and drop
	 * lands — by {@link #COAST_SIDE}. Scaling the whole vector uniformly instead is
	 * what made the broom feel wrong to steer: the speed the thrust built was thrown
	 * away the instant the key came up, and momentum could never be spent.
	 */
	private Vec3 coast() {
		Vec3 facing = Vec3.directionFromRotation(0, getYRot());
		Vec3 motion = getDeltaMovement();
		double ahead = motion.dot(facing);
		Vec3 across = motion.subtract(facing.scale(ahead));
		return facing.scale(ahead * COAST_FWD).add(across.scale(COAST_SIDE));
	}

	/**
	 * Jump key, read through the mixin: {@code jumping} has no public getter.
	 */
	private static boolean isJumping(Player rider) {
		return ((LivingEntityJumpingAccessor) rider).gensokyolegacy$isJumping();
	}

	@Nullable
	public Player getRider() {
		return getFirstPassenger() instanceof Player player ? player : null;
	}

	/**
	 * Whether the rider has been seated long enough for a dismount request: the presses from
	 * the summoning click must not get the player off the broom they just got on.
	 */
	public boolean readyForUse() {
		return riddenTicks >= READY_TICKS;
	}

	/**
	 * Hands the controls to whoever is sitting on the front of the shaft. This is
	 * what makes the vehicle client-authoritative the same way a boat is: the riding
	 * client ticks it and reports the position, which {@code handleMoveVehicle} accepts
	 * only when this returns that player.
	 */
	@Override
	public @Nullable LivingEntity getControllingPassenger() {
		return getRider();
	}

	@Override
	protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
		if (!hasPassenger(passenger)) return;
		Vec3 pos = position().add(Vec3.directionFromRotation(0, getYRot()).scale(SEAT_FORWARD)).add(0, SEAT_UP, 0);
		moveFunction.accept(passenger, pos.x, pos.y, pos.z);
	}

	/**
	 * Right-click the broom itself to get off. Sneak is taken by the descend
	 * key, so it cannot double as the dismount.
	 */
	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		if (!level().isClientSide && getRider() == player) player.stopRiding();
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	/**
	 * A broom is a tool, not a creature: it has no health and cannot be hit.
	 */
	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		return true;
	}

	private static boolean holdsBroom(Player player) {
		return player.getMainHandItem().is(GLItems.BROOM.get()) || player.getOffhandItem().is(GLItems.BROOM.get());
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "all", 0, state -> state.setAndContinue(IDLE)));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	protected void defineSynchedData() {
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}

}