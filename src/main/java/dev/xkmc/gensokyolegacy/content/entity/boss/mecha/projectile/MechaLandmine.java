package dev.xkmc.gensokyolegacy.content.entity.boss.mecha.projectile;

import dev.xkmc.gensokyolegacy.content.entity.boss.mecha.MechaExplosion;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A contact mine the boss throws and a player can pick up after it lands as one single-use item.
 * Once armed it detonates on contact with a living entity or on any damage, including arrows and
 * explosions.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public class MechaLandmine extends ThrowableProjectile implements ItemSupplier {

	public static final EntityDataAccessor<Boolean> DATA_PLAYER =
			SynchedEntityData.defineId(MechaLandmine.class, EntityDataSerializers.BOOLEAN);
	public static final EntityDataAccessor<Boolean> DATA_LANDED =
			SynchedEntityData.defineId(MechaLandmine.class, EntityDataSerializers.BOOLEAN);

	private static final int ARM_TICKS = 20, LIFE = 600;
	private static final double MAX_OWNER_DIST = 32;
	private static final CustomModelData PLAYER_MODEL = new CustomModelData(1);

	private @Nullable UUID ownerId;
	private int armTicks, life = LIFE;
	private boolean armed, exploding;

	public MechaLandmine(EntityType<? extends MechaLandmine> type, Level level) {
		super(type, level);
	}

	public MechaLandmine(Level level, LivingEntity owner) {
		this(GLEntities.MECHA_LANDMINE.get(), owner, level);
	}

	public MechaLandmine(EntityType<? extends MechaLandmine> type, LivingEntity owner, Level level) {
		super(type, owner, level);
		ownerId = owner.getUUID();
		entityData.set(DATA_PLAYER, owner instanceof Player);
	}

	public void launch(LivingEntity owner, Vec3 origin, Vec3 dir, float speed, float upward) {
		setOwner(owner);
		ownerId = owner.getUUID();
		entityData.set(DATA_PLAYER, owner instanceof Player);
		setPos(origin);
		setDeltaMovement(dir.normalize().scale(speed).add(0, upward, 0));
		armTicks = ARM_TICKS;
		armed = false;
		entityData.set(DATA_LANDED, false);
		exploding = false;
		life = LIFE;
		setNoGravity(false);
	}

	public boolean isOwnedBy(LivingEntity entity) {
		return entity.getUUID().equals(ownerId);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_PLAYER, false);
		builder.define(DATA_LANDED, false);
		// arming stays server-side
	}

	public boolean landed() {
		return entityData.get(DATA_LANDED);
	}

	/** The thrown-by-player flag drives the alternate item model on the client. */
	public boolean playerThrown() {
		return entityData.get(DATA_PLAYER);
	}

	/** Pickable so right-click rays reach {@code interact}; the settled mine has no motion. */
	@Override
	public boolean isPickable() {
		return true;
	}

	/** The renderer draws this stack; the model override selects the player-owned variant. */
	@Override
	public ItemStack getItem() {
		ItemStack stack = GLItems.MECHA_LANDMINE_ITEM.get().getDefaultInstance();
		if (playerThrown()) stack.set(DataComponents.CUSTOM_MODEL_DATA, PLAYER_MODEL);
		return stack;
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		if (level().isClientSide()) return InteractionResult.SUCCESS;
		if (!landed() || exploding || isRemoved()) return InteractionResult.PASS;
		ItemStack stack = GLItems.MECHA_LANDMINE_ITEM.get().getDefaultInstance();
		if (!player.getInventory().add(stack)) player.drop(stack, false);
		discard();
		return InteractionResult.CONSUME;
	}

	/** Only an upward-facing impact settles the mine; a wall or ceiling hit leaves it in flight. */
	@Override
	protected void onHitBlock(BlockHitResult result) {
		if (level().isClientSide() || landed() || result.getDirection() != Direction.UP) return;
		setPos(result.getLocation().add(0, getBbHeight() / 2, 0));
		setDeltaMovement(Vec3.ZERO);
		setNoGravity(true);
		entityData.set(DATA_LANDED, true);
	}

	/** Direct contact sets off an armed mine, unless the caller is an ally that has yet to settle. */
	@Override
	protected void onHitEntity(EntityHitResult result) {
		if (level().isClientSide() || !armed || exploding) return;
		if (result.getEntity() instanceof LivingEntity entity && canTrigger(entity)) explode();
	}

	/** Any hit on an armed mine sets it off: arrows, explosions, melee, everything. */
	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (level().isClientSide() || isRemoved() || !armed || exploding) return false;
		explode();
		return true;
	}

	@Override
	public void tick() {
		if (landed()) setDeltaMovement(Vec3.ZERO);
		super.tick();
		if (landed()) setDeltaMovement(Vec3.ZERO);
		if (level().isClientSide() || isRemoved() || exploding) return;
		if (armTicks > 0 && --armTicks == 0) armed = true;
		if (--life <= 0) {
			explode();
			return;
		}
		var owner = getOwner();
		if (owner == null || !owner.isAlive() || distanceToSqr(owner) > MAX_OWNER_DIST * MAX_OWNER_DIST) {
			explode();
			return;
		}
		// a settled mine has no motion for onHitEntity to see, so watch for walk-ins here
		if (landed() && armed && !level().getEntities(EntityTypeTest.forClass(LivingEntity.class),
				getBoundingBox().inflate(1), e -> e.isAlive() && !e.isRemoved() && canTrigger(e)).isEmpty()) {
			explode();
		}
	}

	/** Allies are safe until the mine has settled; enemies can set it off as soon as it is armed. */
	private boolean canTrigger(LivingEntity entity) {
		var owner = getOwner();
		if (owner == null) return true;
		boolean ally = entity == owner || entity.isAlliedTo(owner) || owner.isAlliedTo(entity);
		return !ally || landed();
	}

	private void explode() {
		if (exploding || isRemoved()) return;
		exploding = true;
		MechaExplosion.explodeUnowned(level(), position(), 3);
		discard();
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		if (ownerId != null) tag.putUUID("Owner", ownerId);
		tag.putInt("ArmTicks", armTicks);
		tag.putInt("Life", life);
		tag.putBoolean("Armed", armed);
		tag.putBoolean("Landed", landed());
		tag.putBoolean("PlayerThrown", playerThrown());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
		armTicks = tag.getInt("ArmTicks");
		life = tag.getInt("Life");
		armed = tag.getBoolean("Armed");
		boolean settled = tag.getBoolean("Landed");
		entityData.set(DATA_LANDED, settled);
		if (settled) setNoGravity(true);
		entityData.set(DATA_PLAYER, tag.getBoolean("PlayerThrown"));
	}

}
