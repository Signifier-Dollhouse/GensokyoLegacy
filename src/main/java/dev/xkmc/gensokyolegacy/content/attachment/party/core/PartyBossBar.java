package dev.xkmc.gensokyolegacy.content.attachment.party.core;

import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The party's reward progress as a boss bar, shown to the host and everyone at the table. Each
 * guest's appeal is capped at her own top reward tier before it is added, so one lavish guest
 * cannot fill the bar for the rest. Yuyuko's bar names her; the generic one also counts how many
 * invited characters reached their top tier. Neither form appears below the appeal threshold.
 *
 * @see "doc/design/party/bossbar.md"
 */
public class PartyBossBar {

	/**
	 * Below this total there is nothing worth measuring: a short party's bar would never move.
	 */
	private static final int MIN_TOTAL = 1000;

	private static final Map<ServerLevel, Map<ChunkPos, PartyBossBar>> BARS = new ConcurrentHashMap<>();

	private final ServerBossEvent event = new ServerBossEvent(
			Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
	private final Map<ResourceLocation, Integer> gates = new HashMap<>();

	/**
	 * Yuyuko's own bar names her instead of counting the whole roster; null for a generic party.
	 */
	@Nullable
	private final EntityType<?> solo;

	private PartyBossBar(ServerLevel level, PartyAttachment party) {
		event.setVisible(false);
		var yuyuko = GLEntities.SAIGYOUJI_YUYUKO.get();
		solo = party.roster().contains(yuyuko) ? yuyuko : null;
		for (var type : party.roster()) {
			var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
			if (id != null) gates.put(id, PartyGiftReader.topGate(level.getServer(), type));
		}
	}

	/**
	 * Bring one party's bar up to date. Called on the ticker's 1 Hz phase pass, which is also
	 * where the party's appeal is already read for the advancement trigger.
	 */
	public static void update(ServerLevel level, ChunkPos pos, PartyAttachment party) {
		var bar = BARS.computeIfAbsent(level, e -> new ConcurrentHashMap<>())
				.computeIfAbsent(pos, e -> new PartyBossBar(level, party));
		bar.refresh(level, party);
	}

	/**
	 * Take the bar away when its party ends or its chunk goes away.
	 */
	public static void remove(ServerLevel level, ChunkPos pos) {
		var bars = BARS.get(level);
		if (bars == null) return;
		var bar = bars.remove(pos);
		if (bar != null) bar.event.removeAllPlayers();
		if (bars.isEmpty()) BARS.remove(level, bars);
	}

	/**
	 * Drop every bar of a level that is unloading.
	 */
	public static void clear(ServerLevel level) {
		var bars = BARS.remove(level);
		if (bars == null) return;
		for (var bar : bars.values()) bar.event.removeAllPlayers();
	}

	private void refresh(ServerLevel level, PartyAttachment party) {
		long consumed = 0;
		long needed = 0;
		int satisfied = 0;
		int characters = 0;
		for (var type : party.roster()) {
			if (solo != null && type != solo) continue;
			var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
			int gate = id == null ? 0 : gates.getOrDefault(id, 0);
			if (gate <= 0) continue;
			needed += gate;
			characters++;
			int eaten = Math.min(party.appealOf(type), gate);
			consumed += eaten;
			if (eaten >= gate) satisfied++;
		}
		if (needed <= MIN_TOTAL) {
			event.setVisible(false);
			event.removeAllPlayers();
			return;
		}
		var audience = audience(level, party);
		for (var player : List.copyOf(event.getPlayers()))
			if (!audience.contains(player)) event.removePlayer(player);
		for (var player : audience) event.addPlayer(player);
		event.setVisible(true);
		event.setName(solo == null ? GLLang.Party.BOSS_BAR_GENERIC.get(satisfied, characters, consumed, needed)
				: GLLang.Party.BOSS_BAR_CHARACTER.get(solo.getDescription(), consumed, needed));
		event.setProgress(Mth.clamp((float) consumed / needed, 0, 1));
	}

	/**
	 * The host wherever she is, plus anybody standing close enough to see the table.
	 */
	private static HashSet<ServerPlayer> audience(ServerLevel level, PartyAttachment party) {
		var ans = new HashSet<ServerPlayer>();
		var host = party.host();
		if (host != null && level.getPlayerByUUID(host) instanceof ServerPlayer player) ans.add(player);
		var anchor = party.anchor();
		if (anchor != null) {
			int reach = GLModConfig.SERVER.partyScanDistance.get();
			double sq = (double) reach * reach;
			for (var player : level.players())
				if (player.distanceToSqr(anchor.getCenter()) <= sq) ans.add(player);
		}
		return ans;
	}

}
