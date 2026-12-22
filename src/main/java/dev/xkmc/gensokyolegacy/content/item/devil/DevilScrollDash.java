package dev.xkmc.gensokyolegacy.content.item.devil;

import dev.xkmc.danmakuapi.api.GrazeHelper;
import dev.xkmc.gensokyolegacy.compat.l2lib.Conditionals;
import dev.xkmc.gensokyolegacy.event.DevilScrollEventHandlers;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.l2library.capability.conditionals.ConditionalToken;
import dev.xkmc.l2library.capability.conditionals.TokenKey;
import dev.xkmc.l2library.util.raytrace.RayTraceUtil;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.l2serial.serialization.SerialClass.SerialField;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * The superhuman dash: one three-blocks-per-tick impulse and a token that sweeps the path, hitting
 * each living entity it passes once. Its presence is also the dash's damage immunity.
 *
 * @see "doc/design/item/devils_scroll.md"
 */
@SerialClass
public class DevilScrollDash extends ConditionalToken {

	private static final TokenKey<DevilScrollDash> KEY =
			TokenKey.of(GensokyoLegacy.loc("devils_scroll_dash"));

	private static final double SPEED = 3;
	private static final double KNOCK_SPEED = 3;
	private static final double SNAP_DIST = 2;
	private static final int DURATION = 10;
	private static final double MIN_FORWARD_SPEED = 0.2;
	private static final double HIT_INFLATE = 0.5;

	@SerialField
	private Vec3 dir = Vec3.ZERO;
	@SerialField
	private Vec3 from = Vec3.ZERO;
	@SerialField
	private final ArrayList<Integer> hit = new ArrayList<>();
	@SerialField
	private int tick = 0;

	private boolean visualsSynced;

	/** Client mirror of the server token: 1.20.1 has no attachment to hold this. */
	private static final Set<Integer> CLIENT_DASH = new HashSet<>();

	public static void setClientDashing(int id, boolean active) {
		if (active) CLIENT_DASH.add(id);
		else CLIENT_DASH.remove(id);
	}

	public static void clearClientDashing() {
		CLIENT_DASH.clear();
	}

	/**
	 * Starts (or restarts) the dash on the server. The token's presence is the dash's immunity.
	 */
	public static void start(Player player, @Nullable LivingEntity target) {
		Vec3 dir = RayTraceUtil.getRayTerm(Vec3.ZERO, player.getXRot(), player.getYRot(), 1);
		if (target != null) {
			Vec3 to = target.getBoundingBox().getCenter().subtract(player.getEyePosition());
			if (to.lengthSqr() > 1e-6) {
				Vec3 aim = to.normalize();
				if (player.isShiftKeyDown() || dir.dot(aim) > DevilScrollItem.AIM_COS) dir = aim;
			}
		}
		var token = Conditionals.getOrCreate(player, KEY, DevilScrollDash::new);
		token.dir = dir;
		token.from = player.position();
		token.hit.clear();
		token.tick = 0;
		player.setDeltaMovement(dir.scale(SPEED));
		player.hasImpulse = true;
		player.fallDistance = 0;
		player.hurtMarked = true;
		liftFromGround(player);
		token.syncVisuals(player, true);
	}

	static void liftFromGround(Player player) {
		if (player.onGround()) player.move(MoverType.SELF, new Vec3(0, 1.2F, 0));
	}

	/**
	 * Reads the dash token on the server and its synced presence on the client.
	 */
	public static boolean isDashing(Player player) {
		return player.level().isClientSide()
				? player.isAlive() && CLIENT_DASH.contains(player.getId())
				: Conditionals.hasData(player, KEY);
	}

	@Override
	public boolean tick(Player player) {
		if (!(player.level() instanceof ServerLevel level)) return true;
		tick++;
		Vec3 to = player.position();
		double half = player.getBbWidth() / 2 + HIT_INFLATE;
		AABB box = new AABB(from, to).inflate(half);
		float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
		for (var e : level.getEntitiesOfClass(LivingEntity.class, box,
				e -> e != player && e.isAlive() && !hit.contains(e.getId())
						&& GrazeHelper.shouldPlayerHurt(player, e))) {
			hit.add(e.getId());
			if (e.hurt(player.damageSources().playerAttack(player), damage)) {
				snap(e, player, dir);
				DevilScrollItem.playHitFeedback(e, true);
				DevilScrollEventHandlers.applyKnockback(player, e, dir, KNOCK_SPEED);
			}
		}
		from = to;
		boolean finished = tick > DURATION || player.getDeltaMovement().dot(dir) < MIN_FORWARD_SPEED;
		if (finished || !visualsSynced) syncVisuals(player, !finished);
		return finished;
	}

	private void syncVisuals(Player player, boolean active) {
		visualsSynced = active;
		GensokyoLegacy.HANDLER.toTrackingPlayers(new DevilScrollDashSync(player.getId(), active), player);
	}

	/**
	 * Moves the target {@link #SNAP_DIST} blocks ahead along the full 3D dash direction. It is an
	 * entity move, so block collisions stop or deflect the snap instead of teleporting through walls.
	 */
	private static void snap(LivingEntity target, Player player, Vec3 dir) {
		double len = dir.length();
		if (len < 1e-5) return;
		Vec3 pos = player.position().add(dir.scale(SNAP_DIST / len));
		target.move(MoverType.SELF, pos.subtract(target.position()));
	}

}
