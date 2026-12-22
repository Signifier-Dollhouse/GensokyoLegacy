package dev.xkmc.gensokyolegacy.content.item.devil;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import dev.xkmc.danmakuapi.api.IDanmakuEntity;
import dev.xkmc.danmakuapi.content.entity.ItemLaserEntity;
import dev.xkmc.danmakuapi.init.registrate.DanmakuEntities;
import dev.xkmc.danmakuapi.init.registrate.DanmakuItems;
import dev.xkmc.fastprojectileapi.collision.EntityStorageHelper;
import dev.xkmc.gensokyolegacy.content.item.common.GloveTargeting;
import dev.xkmc.gensokyolegacy.content.item.devil.client.DevilScrollAim;
import dev.xkmc.gensokyolegacy.content.item.spiritual.SpiritualItem;
import dev.xkmc.gensokyolegacy.content.item.spiritual.SpiritualPower;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.data.rpg.ByakurenQDGen;
import dev.xkmc.gensokyolegacy.init.registrate.GLItems;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.gensokyolegacy.init.registrate.GLParticles;
import dev.xkmc.gensokyolegacy.init.registrate.GLSounds;
import dev.xkmc.l2library.util.math.MathHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Devil's Scroll: hand-based attributes in both states, an enabled package that merges the
 * superhuman melee with the devil's lasers, and a spiritual pool that pays for it.
 *
 * @see "doc/design/item/devils_scroll.md"
 */
public class DevilScrollItem extends SpiritualItem implements GloveTargeting {

	/**
	 * The pool a fresh scroll can be charged to.
	 */
	public static final int MAX_POWER = 4000;

	/**
	 * Enabled upkeep, and the idle time after which the scroll falls back to passive.
	 */
	public static final int DRAIN_PER_TICK = 1;
	public static final int IDLE_TIMEOUT = 100;

	/**
	 * A victim this close is a melee target, so the devil's lasers stay silent.
	 */
	public static final double DEVIL_RANGE = 6;

	/**
	 * How far the superhuman aim assist reaches, matching the dash's own reach.
	 */
	public static final double TARGET_RANGE = 32;

	/**
	 * How long a traced target stays usable: two seconds, so a dash a moment after a glance still aims.
	 */
	public static final long TARGET_TTL = 40;

	/**
	 * Cosine of the 20° aim gate: the dash bends onto a cached target only when the view is this
	 * close to it. Sneaking skips the gate. Both sides read the same value, so the camera lock and
	 * the dash agree.
	 */
	public static final double AIM_COS = Math.cos(Math.toRadians(20));

	private static final int TARGET_GLOW = 0xFF8800;

	private static final int DASH_COOLDOWN = 10;
	private static final int JUMP_DURATION = 40;

	/**
	 * Knockback stun, applied on the hit and again when the impact dust fires.
	 */
	public static final int STUN_TICKS = 10;

	private static final float LASER_DAMAGE = 6;
	private static final float LASER_LENGTH = 80;
	private static final int LASER_PREPARE = 5, LASER_SETUP = 5, LASER_DURATION = 20, LASER_CLOSE = 5;
	public static final int LASER_COOLDOWN = 5;

	/**
	 * Distinct ids per hand: modifiers are stored by id, so a scroll in each hand would otherwise
	 * collapse into one set.
	 */
	private static final Multimap<Attribute, AttributeModifier> MAIN_MODIFIERS;
	private static final Multimap<Attribute, AttributeModifier> OFF_MODIFIERS;

	static {
		ImmutableMultimap.Builder<Attribute, AttributeModifier> main = ImmutableMultimap.builder();
		main.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(
				MathHelper.getUUIDFromString("gensokyolegacy:devils_scroll_main_damage"),
				"devils_scroll_main_damage", 7, AttributeModifier.Operation.ADDITION));
		main.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(
				MathHelper.getUUIDFromString("gensokyolegacy:devils_scroll_main_speed"),
				"devils_scroll_main_speed", 1.0, AttributeModifier.Operation.MULTIPLY_BASE));
		MAIN_MODIFIERS = main.build();
		ImmutableMultimap.Builder<Attribute, AttributeModifier> off = ImmutableMultimap.builder();
		off.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(
				MathHelper.getUUIDFromString("gensokyolegacy:devils_scroll_off_damage"),
				"devils_scroll_off_damage", 0.2, AttributeModifier.Operation.MULTIPLY_BASE));
		off.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(
				MathHelper.getUUIDFromString("gensokyolegacy:devils_scroll_off_speed"),
				"devils_scroll_off_speed", 0.5, AttributeModifier.Operation.MULTIPLY_BASE));
		OFF_MODIFIERS = off.build();
	}

	public DevilScrollItem(Properties properties) {
		super(properties.stacksTo(1), MAX_POWER);
	}

	@Override
	public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
		return switch (slot) {
			case MAINHAND -> MAIN_MODIFIERS;
			case OFFHAND -> OFF_MODIFIERS;
			default -> super.getDefaultAttributeModifiers(slot);
		};
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		playHitFeedback(target, false);
		return super.hurtEnemy(stack, target, attacker);
	}

	static void playHitFeedback(LivingEntity target, boolean dash) {
		if (!(target.level() instanceof ServerLevel level)) return;
		Vec3 center = target.getBoundingBox().getCenter();
		level.sendParticles(GLParticles.DEVIL_SCROLL_PUNCH.get(), center.x, center.y, center.z, 1, 0, 0, 0, 0);
		level.playSound(null, center.x, center.y, center.z,
				GLSounds.DEVIL_SCROLL_PUNCH.get(), SoundSource.PLAYERS, 1, 1);
		if (dash) {
			level.sendParticles(GLParticles.DEVIL_SCROLL_SMASH.get(),
					center.x, center.y + 0.45, center.z, 1, 0, 0, 0, 0);
			level.playSound(null, center.x, center.y, center.z,
					GLSounds.DEVIL_SCROLL_SMASH.get(), SoundSource.PLAYERS, 1, 1);
		}
	}

	public static boolean isEnabled(ItemStack stack) {
		return GLItems.DEVILS_SCROLL_ENABLED.has(stack);
	}

	public static void setEnabled(ItemStack stack, boolean enabled) {
		if (enabled) {
			GLItems.DEVILS_SCROLL_ENABLED.set(stack, Unit.INSTANCE);
		} else {
			GLItems.DEVILS_SCROLL_ENABLED.remove(stack);
		}
	}

	/**
	 * Whether the player finished Byakuren's trial; every use path checks it and shuts a locked scroll off.
	 */
	public static boolean isUnlocked(Player player) {
		if (!(player instanceof ServerPlayer sp)) return true;
		return GLMeta.QUEST.type().getOrCreate(sp).getData(ByakurenQDGen.QUEST_DEVIL_SCROLL).completed > 0;
	}

	/**
	 * The enabled state, still inside its idle window and with power left.
	 */
	public static boolean isActive(ItemStack stack) {
		if (!(stack.getItem() instanceof DevilScrollItem)) return false;
		if (!isEnabled(stack)) return false;
		if (SpiritualPower.get(stack) <= 0) return false;
		return GLItems.DEVILS_SCROLL_IDLE.getOrDefault(stack, 0) > 0;
	}

	/**
	 * The scroll's lasers answer either hand, as before the merge.
	 */
	public static boolean isDevil(Player player) {
		return activeIn(player, InteractionHand.OFF_HAND) != null;
	}

	/**
	 * The enabled package, in either hand: the damage rules do not depend on the hand.
	 */
	public static boolean isActive(Player player) {
		return activeIn(player, InteractionHand.MAIN_HAND) != null
				|| activeIn(player, InteractionHand.OFF_HAND) != null;
	}

	/**
	 * The superhuman package needs the scroll in the main hand, not merely somewhere in the inventory.
	 */
	public static boolean isSuperHuman(Player player) {
		return activeIn(player, InteractionHand.MAIN_HAND) != null;
	}

	@Nullable
	private static ItemStack activeIn(Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer sp && !isUnlocked(sp)) return null;
		ItemStack stack = player.getItemInHand(hand);
		return isActive(stack) ? stack : null;
	}

	/**
	 * An active effect just happened: keep the scroll awake for another idle window.
	 */
	public static void refresh(Player player) {
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = activeIn(player, hand);
			if (stack != null) refresh(stack);
		}
	}

	public static void refresh(ItemStack stack) {
		GLItems.DEVILS_SCROLL_IDLE.set(stack, IDLE_TIMEOUT);
	}

	/**
	 * Model-override value for {@code gensokyolegacy:devils_scroll_enabled}: 1 while enabled, so the
	 * open-scroll model is drawn; passive stays on the base model.
	 */
	public static float displayPredicate(ItemStack stack, Level level, LivingEntity entity, int seed) {
		return isEnabled(stack) ? 1 : 0;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!isUnlocked(player)) {
			if (player instanceof ServerPlayer sp) {
				sp.displayClientMessage(GLLang.ItemDevilScroll.LOCKED.get(), true);
			}
			return InteractionResultHolder.fail(stack);
		}
		if (!isEnabled(stack)) {
			if (SpiritualPower.get(stack) <= 0) {
				if (player instanceof ServerPlayer sp) {
					sp.displayClientMessage(GLLang.ItemDevilScroll.NO_POWER.get(), true);
				}
				return InteractionResultHolder.fail(stack);
			}
			if (level.isClientSide()) return InteractionResultHolder.sidedSuccess(stack, true);
			if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.fail(stack);
			setEnabled(stack, true);
			refresh(stack);
			sp.swing(hand, true);
			return InteractionResultHolder.sidedSuccess(stack, false);
		}
		if (hand == InteractionHand.OFF_HAND) return InteractionResultHolder.pass(stack);
		if (level.isClientSide()) {
			// the server bends the dash; this turns the camera so the player sees the same lock
			DevilScrollAim.lockView(player, stack);
			DevilScrollDash.liftFromGround(player);
			return InteractionResultHolder.consume(stack);
		}
		if (!(player instanceof ServerPlayer sp)) {
			return InteractionResultHolder.fail(stack);
		}
		// the shared target cache (glove.md §2): a hint the dash bends onto. Re-checked here, since
		// the cache is client-fed and the hand or mode may have changed since it was traced.
		LivingEntity target = GLMeta.GLOVE_TARGET.type().getOrCreate(sp).resolve(sp, stack);
		if (target != null && !acceptsTarget(stack, sp, target)) target = null;
		DevilScrollDash.start(sp, target);
		refresh(stack);
		sp.getCooldowns().addCooldown(this, DASH_COOLDOWN);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
		if (level.isClientSide()) return;
		if (!(entity instanceof Player player)) return;
		if (!isEnabled(stack)) return;
		if (!isUnlocked(player)) {
			setEnabled(stack, false);
			return;
		}
		int idle = GLItems.DEVILS_SCROLL_IDLE.getOrDefault(stack, 0);
		if (SpiritualPower.get(stack) <= 0 || idle <= 0) {
			setEnabled(stack, false);
			return;
		}
		SpiritualPower.add(stack, -DRAIN_PER_TICK);
		GLItems.DEVILS_SCROLL_IDLE.set(stack, idle - 1);
		if (SpiritualPower.get(stack) <= 0 || idle <= 1) {
			setEnabled(stack, false);
			return;
		}
		if (player.getMainHandItem() == stack && player.tickCount % 20 == 4) {
			player.addEffect(new MobEffectInstance(MobEffects.JUMP, JUMP_DURATION, 1, true, false, false), player);
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
		list.add(GLLang.ItemLores.DEVILS_SCROLL_LORE.get());
		boolean enabled = isEnabled(stack);
		GLLang.ItemDevilScroll state = enabled ? GLLang.ItemDevilScroll.STATE_ENABLED
				: GLLang.ItemDevilScroll.STATE_PASSIVE;
		list.add(GLLang.ItemDevilScroll.STATE.get(state.get()).withStyle(ChatFormatting.GRAY));
		list.add((enabled ? GLLang.ItemDevilScroll.DESC_ENABLED : GLLang.ItemDevilScroll.DESC_PASSIVE)
				.get().withStyle(ChatFormatting.GRAY));
		super.appendHoverText(stack, level, list, flag);
	}

	/**
	 * Four orange lasers from the eye corners, each aimed at the victim's centre so the beams
	 * converge rather than firing parallel.
	 */
	public static void summonLasers(ServerPlayer player, LivingEntity target) {
		ServerLevel level = player.serverLevel();
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 side = look.cross(new Vec3(0, 1, 0));
		side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
		Vec3 center = target.getBoundingBox().getCenter();
		double r = 1.5;
		for (int i = 0; i < 4; i++) {
			double dy = (i & 1) == 0 ? -r : r;
			double dx = (i & 2) == 0 ? -r : r;
			Vec3 origin = eye.add(0, dy, 0).add(side.scale(dx));
			Vec3 dir = center.subtract(origin);
			dir = dir.lengthSqr() < 1e-6 ? look : dir.normalize();
			ItemLaserEntity laser = new ItemLaserEntity(DanmakuEntities.ITEM_LASER.get(), player, level);
			laser.setItem(new ItemStack(DanmakuItems.Laser.LASER.get(DyeColor.ORANGE).get()));
			laser.setup(LASER_DAMAGE, LASER_DURATION, LASER_LENGTH, true, dir);
			laser.setupTime(LASER_PREPARE, LASER_SETUP, LASER_DURATION, LASER_CLOSE);
			laser.setPos(origin);
			EntityStorageHelper.fastAdd(level, laser);
		}
	}

	// ---------- shared target cache (glove.md §2) ----------

	@Override
	public double targetRange() {
		return TARGET_RANGE;
	}

	/**
	 * False: the dash plows into what stands in the way rather than refusing to aim at it.
	 */
	@Override
	public boolean blockedByBlocks() {
		return false;
	}

	@Override
	public long targetTtl() {
		return TARGET_TTL;
	}

	/**
	 * Only the active package aims, and only from the main hand: the off-hand scroll is a stat
	 * stick and a laser stick, so it must not light up a target it can never dash at.
	 */
	@Override
	public boolean acceptsTarget(ItemStack stack, Player holder, LivingEntity candidate) {
		return isActive(stack)
				&& holder.getMainHandItem() == stack
				&& candidate != holder && !candidate.isSpectator()
				&& IDanmakuEntity.canHurt(holder, candidate);
	}

	@Nullable
	@Override
	public Integer targetGlow(ItemStack stack) {
		return isActive(stack) ? TARGET_GLOW : null;
	}

}
