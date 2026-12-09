package dev.xkmc.gensokyolegacy.content.entity.boss.mecha;

import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A contact mine the boss throws and a player can pick up as one single-use item. Once armed it
 * detonates on contact with a living entity or on any damage, including arrows and explosions.
 *
 * @see "doc/design/boss/mecha_bot.md"
 */
public class MechaLandmine extends ThrowableProjectile implements ItemSupplier {

	private static final int ARM_TICKS = 20, LIFE = 600;
	private static final double MAX_OWNER_DIST = 32;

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
	}

	public void launch(LivingEntity owner, Vec3 origin, Vec3 dir, float speed, float upward) {
		setOwner(owner);
		ownerId = owner.getUUID();
		setPos(origin);
		setDeltaMovement(dir.normalize().scale(speed).add(0, upward, 0));
		armTicks = ARM_TICKS;
		armed = false;
		exploding = false;
		life = LIFE;
		setNoGravity(false);
	}

	public boolean isOwnedBy(LivingEntity entity) {
		return entity.getUUID().equals(ownerId);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		// the arming state is server-side only
	}

	@Override
	public ItemStack getItem() {
		return GLItems.MECHA_LANDMINE_ITEM.get().getDefaultInstance();
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		if (level().isClientSide()) return InteractionResult.SUCCESS;
		ItemStack stack = getItem();
		if (!player.getInventory().add(stack)) player.drop(stack, false);
		discard();
		return InteractionResult.CONSUME;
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
		super.tick();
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
		if (armed && !level().getEntities(EntityTypeTest.forClass(LivingEntity.class),
				getBoundingBox().inflate(1), e -> e.isAlive() && !e.isRemoved()).isEmpty()) explode();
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
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
		armTicks = tag.getInt("ArmTicks");
		life = tag.getInt("Life");
		armed = tag.getBoolean("Armed");
	}

}
