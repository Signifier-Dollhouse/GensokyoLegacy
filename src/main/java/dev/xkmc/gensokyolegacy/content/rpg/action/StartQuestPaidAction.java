package dev.xkmc.gensokyolegacy.content.rpg.action;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.gensokyolegacy.content.item.currency.CoinPurse;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;

/**
 * {@link StartQuestAction} with a price: the coins leave the purse only when the quest actually
 * starts, so a click that raced the window costs nothing and a refused start is never charged.
 */
public record StartQuestPaidAction(int coins) implements DialogAction<StartQuestPaidAction> {

	public static final MapCodec<StartQuestPaidAction> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.INT.optionalFieldOf("coins", 1).forGetter(StartQuestPaidAction::coins)
	).apply(i, StartQuestPaidAction::new));

	@Override
	public void execute(ActionContext context) {
		var quest = context.quest();
		if (quest.isEmpty()) return;
		// same guards as the free action: a guest never hands out new work
		if (context.character().isVisiting() || context.character().isPartying()) return;
		var holder = quest.get();
		var sp = context.sp();
		var quests = GLMeta.QUEST.type().getOrCreate(sp);
		var id = holder.unwrapKey().orElseThrow().location();
		var data = quests.getData(id);
		// a second click while the quest is already running must not charge again
		if (data.started || !data.canStart(sp, holder.value())) return;
		if (!CoinPurse.pay(sp, coins)) {
			sp.displayClientMessage(GLLang.Quest.NEED_COINS.get(coins), true);
			return;
		}
		quests.start(sp, holder, context.character());
	}

	@Override
	public MapCodec<StartQuestPaidAction> codec() {
		return CODEC;
	}

}
