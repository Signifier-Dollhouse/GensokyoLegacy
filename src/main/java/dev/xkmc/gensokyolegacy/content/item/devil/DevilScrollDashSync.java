package dev.xkmc.gensokyolegacy.content.item.devil;

import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.l2serial.network.SerialPacketBase;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;

public record DevilScrollDashSync(int entityId, boolean active) implements SerialPacketBase<DevilScrollDashSync> {

	@Override
	public void handle(Player receiver) {
		if (!(receiver.level().getEntity(entityId) instanceof Player player)) return;
		var attachment = GLMeta.DEVILS_SCROLL_DASH.get();
		if (active) {
			player.setData(attachment, Unit.INSTANCE);
		} else {
			player.removeData(attachment);
		}
	}

}
