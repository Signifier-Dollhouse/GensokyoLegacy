package dev.xkmc.gensokyolegacy.event;

import dev.xkmc.danmakuapi.content.entity.DanmakuLaserEntity;
import dev.xkmc.gensokyolegacy.content.effect.StunEffect;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollAttackToken;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollDash;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollDashSync;
import dev.xkmc.gensokyolegacy.content.item.devil.DevilScrollItem;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The scroll's four reactions: devil lasers on a distant non-laser hit, fall immunity, the
 * superhuman knockback rules, and dash immunity.
 *
 * @see "doc/design/item/devils_scroll.md"
 */
@EventBusSubscriber(modid = GensokyoLegacy.MODID)
public class DevilScrollEventHandlers {

	private static final double LAUNCH_UP = 1.0;
	private static final double SLAM_DOWN = -1.5;
	private static final double KNOCK_SPEED = 2.0;

	/**
	 * Damage that bypasses invulnerability (commands, creative players) still lands.
	 */
	@SubscribeEvent
	public static void onInvulnerability(EntityInvulnerabilityCheckEvent event) {
		if (event.getEntity().level().isClientSide) return;
		if (!(event.getEntity() instanceof Player player)) return;
		DamageSource source = event.getSource();
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.isCreativePlayer()) return;
		if (DevilScrollDash.isDashing(player)) event.setInvulnerable(true);
	}

	@SubscribeEvent
	public static void onStartTracking(PlayerEvent.StartTracking event) {
		if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer player
				&& DevilScrollDash.isDashing(player)) {
			GensokyoLegacy.HANDLER.toClientPlayer(new DevilScrollDashSync(player.getId(), true), viewer);
		}
	}

	@SubscribeEvent
	public static void onDamage(LivingDamageEvent.Post event) {
		if (event.getNewDamage() <= 0) return;
		DamageSource source = event.getSource();
		if (!(source.getEntity() instanceof ServerPlayer player)) return;
		// the scroll's own lasers are owned by the player: without this they would chain forever
		if (source.getDirectEntity() instanceof DanmakuLaserEntity) return;
		if (!DevilScrollItem.isDevil(player)) return;
		// a close hit is the superhuman package; only a distant victim calls the lasers
		DevilScrollItem.refresh(player);
		if (player.distanceToSqr(event.getEntity()) <= DevilScrollItem.DEVIL_RANGE * DevilScrollItem.DEVIL_RANGE) return;
		if (player.getCooldowns().isOnCooldown(GLItems.DEVILS_SCROLL.get())) return;
		player.getCooldowns().addCooldown(GLItems.DEVILS_SCROLL.get(), DevilScrollItem.LASER_COOLDOWN);
		DevilScrollItem.summonLasers(player, event.getEntity());
	}

	@SubscribeEvent
	public static void onFall(LivingFallEvent event) {
		if (event.getEntity() instanceof Player player && DevilScrollItem.isSuperHuman(player)) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onKnockback(LivingKnockBackEvent event) {
		LivingEntity target = event.getEntity();
		if (target instanceof Player player && DevilScrollItem.isSuperHuman(player)) {
			event.setCanceled(true);
			return;
		}
		if (!(target.getLastHurtByMob() instanceof Player player)) return;
		if (!DevilScrollItem.isSuperHuman(player)) return;
		if (player.isShiftKeyDown()) {
			launch(event, player, target, LAUNCH_UP);
		} else if (!player.onGround()) {
			launch(event, player, target, SLAM_DOWN);
		} else {
			launch(event, player, target, target.onGround() ? 0.4 : 0);
		}
	}

	/**
	 * Dash hits knock the target along the dash direction instead of away from the player.
	 */
	public static void applyKnockback(Player player, LivingEntity target, Vec3 dir, double speed) {
		if (target instanceof Player other && DevilScrollItem.isSuperHuman(other)) return;
		double len = dir.length();
		setMotion(player, target, len > 1e-6 ? dir.scale(speed / len) : Vec3.ZERO);
	}

	/**
	 * Every variant overwrites the whole motion: vanilla halves the target's velocity and caps the
	 * on-ground lift, so the target's previous speed is ignored.
	 */
	private static void launch(LivingKnockBackEvent event, Player player, LivingEntity target, double y) {
		event.setCanceled(true);
		double x = event.getRatioX();
		double z = event.getRatioZ();
		double len = Math.sqrt(x * x + z * z);
		if (len > 1e-5) {
			x = -x / len * KNOCK_SPEED;
			z = -z / len * KNOCK_SPEED;
		} else {
			x = 0;
			z = 0;
		}
		setMotion(player, target, new Vec3(x, y, z));
		target.level().playSound(null, target.getX(), target.getY(), target.getZ(),
				SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 1F, 1F);
	}

	private static void setMotion(Player player, LivingEntity target, Vec3 v) {
		target.setDeltaMovement(v);
		target.hasImpulse = true;
		if (target instanceof Player other) other.hurtMarked = true;
		if (target == player) return;
		StunEffect.apply(target, DevilScrollItem.STUN_TICKS);
		DevilScrollAttackToken.track(player, target, v);
	}

}
