package dev.xkmc.gensokyolegacy.content.rpg.network;

import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeSpeech;
import dev.xkmc.gensokyolegacy.content.ui.trade.TradeMenu;
import dev.xkmc.l2serial.network.SerialPacketBase;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public record TradeFeedbackToClient(int containerId, ResourceLocation offer,
		TradeSpeech.Trigger outcome) implements SerialPacketBase<TradeFeedbackToClient> {

	@Override
	public void handle(Player player) {
		if (player.containerMenu instanceof TradeMenu menu && menu.containerId == containerId)
			menu.addFeedback(this);
	}

}
