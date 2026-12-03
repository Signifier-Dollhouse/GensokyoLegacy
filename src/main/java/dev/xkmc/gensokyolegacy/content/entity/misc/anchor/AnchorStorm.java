package dev.xkmc.gensokyolegacy.content.entity.misc.anchor;

import dev.xkmc.danmakuapi.content.entity.ItemBulletEntity;
import dev.xkmc.danmakuapi.content.spell.mover.RectMover;
import dev.xkmc.danmakuapi.init.registrate.DanmakuEntities;
import dev.xkmc.fastprojectileapi.collision.EntityStorageHelper;
import dev.xkmc.gensokyolegacy.content.effect.StunEffect;
import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Trail, burst and area damage shared by the unbound storm anchors.
 *
 * @see "doc/design/item/minamitsu_anchor.md"
 */
public final class AnchorStorm {

	private static final int MAX_TRAIL = 160;
	private static final double BURST_SPEED = 0.7;
	private static final int TRAIL_LIFE = 40;
	private static final Vec3 GRAVITY = new Vec3(0, -0.05, 0);
	private static final int SMASH_SEARCH = 4;

	private AnchorStorm() {
	}

	/**
	 * Sheds one falling danmaku with no initial speed per tick; returns the new trail budget.
	 */
	public static int shedTrail(Entity self, Entity owner, int spent) {
		if (spent >= MAX_TRAIL || !stormDanmaku()) return spent;
		var r = self.level().random;
		var vec = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).scale(0.02);
		spawn(self, owner, vec, TRAIL_LIFE + r.nextInt(11));
		return spent + 1;
	}

	/**
	 * Area damage on impact, plus the gravitational burst.
	 */
	public static void impact(Entity self, @Nullable Entity owner, float damage) {
		areaDamage(self, owner, self.position(), GLModConfig.SERVER.anchorStormRadius.get(), damage);
		if (stormDanmaku()) burst(self, owner);
	}

	/**
	 * Hurts every living entity within {@code radius} of {@code at}, gated like every danmaku hit.
	 */
	public static void areaDamage(Entity self, @Nullable Entity owner, Vec3 at, double radius, float damage) {
		if (owner == null) return;
		hurtArea(self.level(), owner, self.damageSources().thrown(self, owner), at, radius, damage);
	}

	/**
	 * The anchor's cancelled melee: the swing hits everything around the clicked target for the
	 * wielder's attack damage, and spends the attack cooldown as a vanilla hit would.
	 */
	public static void melee(Player player, Vec3 at, double radius) {
		float scale = player.getAttackStrengthScale(0.5F);
		float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE)
				* (0.2F + scale * scale * 0.8F);
		player.resetAttackStrengthTicker();
		hurtArea(player.level(), player, player.damageSources().playerAttack(player), at, radius, damage);
		smashAt(player.level(), at);
	}

	/**
	 * Mace-smash feedback for a hit on a block face, where the particle samples that block.
	 */
	public static void smash(Level level, BlockPos pos) {
		playSmash(level, Vec3.atCenterOf(pos));
		if (level instanceof ServerLevel sl) {
			BlockState state = level.getBlockState(pos);
			if (!state.isAir())
				sl.levelEvent(null, LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
		}
	}

	/**
	 * Mace-smash feedback for an entity or area hit, which has no block face: the dust comes from
	 * the first non-air block below, and a hit with nothing under it only plays the sound.
	 */
	public static void smashAt(Level level, Vec3 at) {
		playSmash(level, at);
		BlockPos pos = supportBelow(level, at);
		if (pos != null && level instanceof ServerLevel sl)
			sl.levelEvent(null, LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(level.getBlockState(pos)));
	}

	private static void playSmash(Level level, Vec3 at) {
		level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1F, 1F);
	}

	@Nullable
	private static BlockPos supportBelow(Level level, Vec3 at) {
		BlockPos pos = BlockPos.containing(at).below();
		for (int i = 0; i < SMASH_SEARCH && level.getBlockState(pos).isAir(); i++)
			pos = pos.below();
		return level.getBlockState(pos).isAir() ? null : pos;
	}

	private static void hurtArea(Level level, Entity owner, DamageSource source, Vec3 at,
								 double radius, float damage) {
		AABB box = new AABB(at.subtract(radius, radius, radius), at.add(radius, radius, radius));
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
			if (target == owner) continue;
			if (target.isAlliedTo(owner)) continue;
			if (target.position().distanceToSqr(at) > radius * radius) continue;
			target.hurt(source, damage);
			if (target.getRandom().nextFloat() < GLModConfig.SERVER.anchorStunChance.get())
				StunEffect.apply(target, StunEffect.STUN_TICKS);
		}
	}

	private static void burst(Entity self, @Nullable Entity owner) {
		self.level().playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST,
				SoundSource.PLAYERS, 1F, 1F);
		Vec3 forward = self.getDeltaMovement().normalize();
		if (forward.lengthSqr() < 1e-6) forward = new Vec3(0, 1, 0);
		var r = self.level().random;
		for (int i = 0; i < 300; i++) {
			Vec3 dir = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian())
					.add(forward.scale(1.2));
			if (dir.lengthSqr() < 1e-6) dir = forward;
			spawn(self, owner, dir.normalize().scale(BURST_SPEED), TRAIL_LIFE + r.nextInt(11));
		}
	}

	private static void spawn(Entity self, @Nullable Entity owner, Vec3 vec, int life) {
		if (!(self.level() instanceof ServerLevel sl)) return;
		ItemStack stack = new ItemStack(GLItems.DROPLET.get());
		ItemBulletEntity danmaku = new ItemBulletEntity(DanmakuEntities.ITEM_DANMAKU.get(), 0, 0, 0, sl);
		if (owner != null) danmaku.setOwner(owner);
		danmaku.setItem(stack);
		danmaku.setup(1, life, false, false, vec);
		danmaku.setPos(self.position());
		danmaku.mover = new RectMover(self.position(), vec, GRAVITY);
		EntityStorageHelper.fastAdd(sl, danmaku);
	}

	private static boolean stormDanmaku() {
		return GLModConfig.SERVER.anchorStormDanmaku.get();
	}

}
