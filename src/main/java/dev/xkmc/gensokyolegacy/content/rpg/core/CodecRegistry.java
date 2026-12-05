package dev.xkmc.gensokyolegacy.content.rpg.core;

import dev.xkmc.gensokyolegacy.content.rpg.action.*;
import dev.xkmc.gensokyolegacy.content.rpg.condition.*;
import dev.xkmc.gensokyolegacy.content.rpg.dialog.*;
import dev.xkmc.gensokyolegacy.content.rpg.quest.Quest;
import dev.xkmc.gensokyolegacy.content.rpg.quest.QuestCondition;
import dev.xkmc.gensokyolegacy.content.rpg.quest.QuestReward;
import dev.xkmc.gensokyolegacy.content.rpg.requirement.*;
import dev.xkmc.gensokyolegacy.content.rpg.reward.ExpReward;
import dev.xkmc.gensokyolegacy.content.rpg.reward.LootTableReward;
import dev.xkmc.gensokyolegacy.content.rpg.reward.ReputationReward;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeOffer;
import dev.xkmc.gensokyolegacy.content.rpg.trade.TradeSpeech;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.compat.l2lib.DatapackReg;
import dev.xkmc.gensokyolegacy.compat.l2lib.CdcVal;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public class CodecRegistry {

	public static class Keys {

		public static final ResourceKey<Registry<Dialog>> DIALOG = ResourceKey.createRegistryKey(GensokyoLegacy.loc("dialog"));
		public static final ResourceKey<Registry<DialogStarter>> STARTER = ResourceKey.createRegistryKey(GensokyoLegacy.loc("dialog_starter"));
		public static final ResourceKey<Registry<Quest>> QUEST = ResourceKey.createRegistryKey(GensokyoLegacy.loc("quest"));
		public static final ResourceKey<Registry<TradeOffer>> TRADE = ResourceKey.createRegistryKey(GensokyoLegacy.loc("trade"));
		public static final ResourceKey<Registry<TradeSpeech>> TRADE_SPEECH = ResourceKey.createRegistryKey(GensokyoLegacy.loc("trade_speech"));

	}

	public static final CodecRegistryInstance<DialogOption<?>> OPTION = CodecRegistryInstance.of("option");
	public static final CodecRegistryInstance<DialogAction<?>> ACTION = CodecRegistryInstance.of("action");
	public static final CodecRegistryInstance<QuestCondition<?>> CONDITION = CodecRegistryInstance.of("condition");
	public static final CodecRegistryInstance<QuestRequirement<?, ?>> REQUIREMENT = CodecRegistryInstance.of("requirement");
	public static final CodecRegistryInstance<QuestReward<?>> REWARD = CodecRegistryInstance.of("reward");

	public static final DatapackReg<Dialog> DIALOG = GensokyoLegacy.REG.dataReg("dialog", Dialog.CODEC);
	public static final DatapackReg<DialogStarter> STARTER = GensokyoLegacy.REG.dataReg("dialog_starter", DialogStarter.CODEC);
	public static final DatapackReg<Quest> QUEST = GensokyoLegacy.REG.dataReg("quest", Quest.CODEC);
	public static final DatapackReg<TradeOffer> TRADE = GensokyoLegacy.REG.dataReg("trade", TradeOffer.CODEC);
	public static final DatapackReg<TradeSpeech> TRADE_SPEECH = GensokyoLegacy.REG.dataReg("trade_speech", TradeSpeech.CODEC);

	public static final CdcVal<SimpleDialogOption> SIMPLE_OPTION = OPTION.reg("simple", SimpleDialogOption.CODEC);
	public static final CdcVal<GroupDialogOption> GROUP_OPTION = OPTION.reg("group", GroupDialogOption.CODEC);
	public static final CdcVal<RandomDialogOption> RANDOM_OPTION = OPTION.reg("random", RandomDialogOption.CODEC);
	public static final CdcVal<ConditionalDialogOption> CONDITIONAL_OPTION = OPTION.reg("conditional", ConditionalDialogOption.CODEC);

	public static final CdcVal<StartQuestAction> START_QUEST = ACTION.reg("start_quest", StartQuestAction.CODEC);
	public static final CdcVal<StartQuestPaidAction> START_QUEST_PAID = ACTION.reg("start_quest_paid", StartQuestPaidAction.CODEC);
	public static final CdcVal<CompleteQuestAction> COMPLETE_QUEST = ACTION.reg("complete_quest", CompleteQuestAction.CODEC);
	public static final CdcVal<GiveMobEffectAction> GIVE_MOB_EFFECT = ACTION.reg("give_mob_effect", GiveMobEffectAction.CODEC);
	public static final CdcVal<SetTimerAction> SET_TIMER = ACTION.reg("set_timer", SetTimerAction.CODEC);
	public static final CdcVal<GiftReturnAction> GIFT_RETURN_ACTION = ACTION.reg("gift_return", GiftReturnAction.CODEC);
	public static final CdcVal<GiveItemAction> GIVE_ITEM = ACTION.reg("give_item", GiveItemAction.CODEC);

	public static final CdcVal<HasAdvancementCondition> HAS_ADV = CONDITION.reg("has_advancement", HasAdvancementCondition.CODEC);
	public static final CdcVal<HasQuestCompletedCondition> HAS_QUEST = CONDITION.reg("has_quest_completed", HasQuestCompletedCondition.CODEC);
	public static final CdcVal<HasItemCondition> HAS_ITEM = CONDITION.reg("has_item", HasItemCondition.CODEC);
	public static final CdcVal<HasCoinsCondition> HAS_COINS = CONDITION.reg("has_coins", HasCoinsCondition.CODEC);
	public static final CdcVal<TimerCondition> TIMER = CONDITION.reg("timer", TimerCondition.CODEC);
	public static final CdcVal<SelfReputationCondition> SELF_REP = CONDITION.reg("self_reputation", SelfReputationCondition.CODEC);
	public static final CdcVal<OtherReputationCondition> OTHER_REP = CONDITION.reg("other_reputation", OtherReputationCondition.CODEC);
	public static final CdcVal<AnyCondition> ANY = CONDITION.reg("any", AnyCondition.CODEC);
	public static final CdcVal<HomeBoundCondition> HOME_BOUND = CONDITION.reg("home_bound", HomeBoundCondition.CODEC);
	public static final CdcVal<PartyCondition> PARTY = CONDITION.reg("party", PartyCondition.CODEC);
	public static final CdcVal<GiftReturnCondition> GIFT_RETURN = CONDITION.reg("gift_return", GiftReturnCondition.CODEC);
	public static final CdcVal<VisitStructureCondition> VISIT_STRUCTURE = CONDITION.reg("visit_structure", VisitStructureCondition.CODEC);
	public static final CdcVal<MissingTowerNearCondition> TOWER_NEAR = CONDITION.reg("missing_tower_near", MissingTowerNearCondition.CODEC);
	public static final CdcVal<DailyChanceCondition> DAILY_CHANCE = CONDITION.reg("daily_chance", DailyChanceCondition.CODEC);

	public static final CdcVal<KillMobRequirement> KILL_MOB_REQ = REQUIREMENT.reg("kill_mob", KillMobRequirement.CODEC);
	public static final CdcVal<KillEnemyRequirement> KILL_ENEMY_REQ = REQUIREMENT.reg("kill_enemy", KillEnemyRequirement.CODEC);
	public static final CdcVal<MeritKillRequirement> MERIT_KILL_REQ = REQUIREMENT.reg("merit_kill", MeritKillRequirement.CODEC);
	public static final CdcVal<SubmitItemRequirement> SUBMIT_ITEM_REQ = REQUIREMENT.reg("submit_item", SubmitItemRequirement.CODEC);
	public static final CdcVal<HasItemRequirement> HAS_ITEM_REQ = REQUIREMENT.reg("has_item", HasItemRequirement.CODEC);
	public static final CdcVal<KoishiHatRequirement> KOISHI_HAT_REQ = REQUIREMENT.reg("koishi_hat", KoishiHatRequirement.CODEC);
	public static final CdcVal<RollItemRequirement> ROLL_ITEM_REQ = REQUIREMENT.reg("roll_item", RollItemRequirement.CODEC);
	public static final CdcVal<RaidVictoryRequirement> RAID_VICTORY_REQ = REQUIREMENT.reg("raid_victory", RaidVictoryRequirement.CODEC);
	public static final CdcVal<MissingTowerRequirement> MISSING_TOWER_REQ = REQUIREMENT.reg("missing_tower", MissingTowerRequirement.CODEC);
	public static final CdcVal<PartyAidRequirement> PARTY_AID_REQ = REQUIREMENT.reg("party_aid", PartyAidRequirement.CODEC);

	public static final CdcVal<LootTableReward> LOOT_REWARD = REWARD.reg("loot_table", LootTableReward.CODEC);
	public static final CdcVal<ExpReward> EXP_REWARD = REWARD.reg("exp", ExpReward.CODEC);
	public static final CdcVal<ReputationReward> REPUTATION_REWARD = REWARD.reg("reputation", ReputationReward.CODEC);

	public static void register() {

	}

}
