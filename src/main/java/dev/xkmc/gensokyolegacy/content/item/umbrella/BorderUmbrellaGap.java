package dev.xkmc.gensokyolegacy.content.item.umbrella;

import dev.xkmc.gensokyolegacy.content.particle.GapParticleOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/**
 * The gaps an open umbrella leaves in the air under its canopy. Client-side only: the canopy hangs off an
 * arm pose, so only the client knows where it is, and the place holds still for every viewer.
 *
 * @see "doc/design/item/border_umbrella.md"
 */
public final class BorderUmbrellaGap {

	private static final int INTERVAL = 8;
	/**
	 * The canopy spans 22 of the model's 16-unit blocks across its diagonal in the 0.85-scaled hand pose,
	 * so a gap stays inside roughly this radius around the centre.
	 */
	private static final double RADIUS = 0.45;
	/**
	 * The canopy underside sits roughly two blocks above the feet once the 50-degree arm pose lifts the hand,
	 * and the gaps appear between it and the player's head.
	 */
	private static final double MIN_Y = 1.55, MAX_Y = 2.05;
	/**
	 * Pushed behind the body so a first-person view looks through the gaps instead of at them.
	 */
	private static final double BEHIND = 0.45;
	/**
	 * The holding arm carries the canopy to its side, so the gaps follow the hand that holds the umbrella.
	 */
	private static final double LATERAL = 0.25;

	private BorderUmbrellaGap() {
	}

	public static void tick() {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		for (Player player : level.players()) {
			if (player.tickCount % INTERVAL != 0) continue;
			HumanoidArm main = player.getMainArm();
			if (BorderUmbrellaItem.isOpen(player.getMainHandItem())) emit(level, player, main);
			if (BorderUmbrellaItem.isOpen(player.getOffhandItem())) emit(level, player, main.getOpposite());
		}
	}

	private static void emit(ClientLevel level, Player player, HumanoidArm arm) {
		RandomSource random = player.getRandom();
		float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
		float forwardX = -Mth.sin(yaw), forwardZ = Mth.cos(yaw);
		float rightX = -Mth.cos(yaw), rightZ = -Mth.sin(yaw);
		double angle = random.nextDouble() * Mth.TWO_PI;
		// the square root keeps the disc even instead of crowding its middle
		double radius = Math.sqrt(random.nextDouble()) * RADIUS;
		double lat = LATERAL + Math.sin(angle) * radius;
		double side = arm == HumanoidArm.RIGHT ? lat : -lat;
		double behind = Math.abs(Math.cos(angle)) * radius;
		double x = player.getX() - forwardX * behind + rightX * side;
		double z = player.getZ() - forwardZ * behind + rightZ * side;
		double y = player.getY() + MIN_Y + random.nextDouble() * (MAX_Y - MIN_Y);
		level.addParticle(GapParticleOptions.DEFAULT, x, y, z, 0, 0, 0);
	}

}
