package dev.xkmc.gensokyolegacy.content.item.devil;

import dev.xkmc.l2serial.network.RecordPacketBase;
import net.minecraft.world.entity.player.Player;

/**
 * Server -> client dash state. 1.20.1 has no attachment to mirror the token into, so the
 * receiving client keeps the id in {@link DevilScrollDash}.
 */
public record DevilScrollDashSync(int entityId, boolean active) implements RecordPacketBase {

	@Override
	public void handle(Player receiver) {
		if (receiver.level().getEntity(entityId) instanceof Player player) {
			DevilScrollDash.setClientDashing(player.getId(), active);
		}
	}

}
