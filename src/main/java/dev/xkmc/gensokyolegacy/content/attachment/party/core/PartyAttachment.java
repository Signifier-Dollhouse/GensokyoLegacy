package dev.xkmc.gensokyolegacy.content.attachment.party.core;

import dev.xkmc.gensokyolegacy.content.attachment.area.ChunkPosRange;
import dev.xkmc.gensokyolegacy.init.data.GLModConfig;
import dev.xkmc.gensokyolegacy.init.registrate.GLMeta;
import dev.xkmc.l2library.capability.entity.GeneralCapabilityTemplate;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.l2serial.serialization.SerialClass.SerialField;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

/**
 * One party's state, on the chunk holding the centre of its food. The roster is frozen at
 * send and never recomputed, which is what lets a preview predict a send exactly.
 *
 * @see "doc/design/party/state.md"
 */
@SerialClass
public class PartyAttachment extends GeneralCapabilityTemplate<LevelChunk, PartyAttachment> {

	public static final Capability<PartyAttachment> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {
	});

	public enum Phase {
		IDLE, GATHERING, FEASTING, CLOSING
	}

	@SerialField
	private UUID host;

	@SerialField
	private BlockPos anchor;

	/**
	 * The chunk this party is owned by; also where the driver looks for it.
	 */
	@SerialField
	private ChunkPos chunk;

	@SerialField
	private Phase phase = Phase.IDLE;

	@SerialField
	private long startedAt;

	@SerialField
	private final ArrayList<EntityType<?>> roster = new ArrayList<>();

	@SerialField
	private final ArrayList<UUID> guests = new ArrayList<>();

	/**
	 * The spread's hunger at send time — the guests' shared budget.
	 */
	@SerialField
	private int hungerBudget;

	/**
	 * Hunger the guests have actually been served, against {@link #hungerBudget}.
	 */
	@SerialField
	private int hungerServed;

	/**
	 * What the table was worth by the end — the counter the host is paid from.
	 */
	@SerialField
	private int appealServed;

	/**
	 * The same appeal split by guest type, so the bar can cap each character at her own top tier.
	 */
	@SerialField
	private final HashMap<ResourceLocation, Integer> appealByType = new HashMap<>();

	/**
	 * Fast: a second course should be noticed while the table is still full of people, and the
	 * remaining-food check has to see the whole region the send's scan did.
	 */
	private static final int RESCAN = 40;

	/**
	 * The spread as of the last rescan; serialized so a resumed party keeps it.
	 */
	@SerialField
	private final ArrayList<BlockPos> food = new ArrayList<>();

	/**
	 * Every chair the last rescan's walk reached.
	 */
	@SerialField
	private final ArrayList<BlockPos> seats = new ArrayList<>();

	/**
	 * The seating plan: chair to guest. First-write-wins, and pruned only by the rescan
	 * when a chair goes away.
	 */
	@SerialField
	private final HashMap<BlockPos, UUID> claims = new HashMap<>();

	/**
	 * When both lists were last rebuilt.
	 */
	@SerialField
	private long foodScannedAt;

	/**
	 * Bumped whenever the chair list changes, so a guest can notice her chair is gone.
	 */
	@SerialField
	private int layoutVersion;

	/**
	 * Roster entries admitted so far. {@link PartyTicker} admits one per pass, and its pass
	 * is one a second.
	 */
	@SerialField
	private int admitted = 0;

	/**
	 * Consecutive empty food rescans; the party ends on the second.
	 */
	@SerialField
	private int emptyScans = 0;

	/**
	 * Backstop against one stuck guest pinning the chunk's party open for ever, stamped from the
	 * last unseat rather than from CLOSING — see {@link #startClosingClock}.
	 */
	@SerialField
	private long closingAt = 0;

	/**
	 * When the next gathering rocket is due, or 0 while nobody is sitting at the table yet. Held
	 * here rather than in the ticker so a chunk unload does not restart the gap.
	 */
	@SerialField
	private long sparkAt = 0;

	/**
	 * Hunger Mystia promised but has not put on a grill yet. Counts towards the budget while it
	 * waits, so the guests drawn at send are fed by food that is not physically there yet.
	 */
	@SerialField
	private int aidHunger;

	/**
	 * Whether promised food has not reached a grill yet. Held here rather than on the helper so an
	 * unloaded Mystia does not make the party read an empty table as the spread being gone.
	 */
	@SerialField
	private boolean aidPending;

	/**
	 * Mystia herself, while she is working this party.
	 */
	@Nullable
	@SerialField
	private UUID helper;

	@SerialField
	private boolean helperActive;

	// Not a SerialField, so null in a freshly deserialized attachment. Every lookup goes
	// through the helpers below, which rebind it.
	@Nullable
	private LevelChunk owner;

	/**
	 * Whether this chunk already hosts a party; the send-time overlap guard reads this.
	 */
	public boolean active() {
		return phase != Phase.IDLE;
	}

	public Phase phase() {
		return phase;
	}

	@Nullable
	public UUID host() {
		return host;
	}

	@Nullable
	public BlockPos anchor() {
		return anchor;
	}

	@Nullable
	public ChunkPos chunk() {
		return chunk;
	}

	public long startedAt() {
		return startedAt;
	}

	public List<EntityType<?>> roster() {
		return roster;
	}

	public List<UUID> guests() {
		return guests;
	}

	public int hungerBudget() {
		return hungerBudget;
	}

	public int hungerServed() {
		return hungerServed;
	}

	/**
	 * Appeal the guests have actually been served; what the host is paid from.
	 */
	public int appealServed() {
		return appealServed;
	}

	/**
	 * Appeal this character's guests have consumed, before any tier cap.
	 */
	public int appealOf(EntityType<?> type) {
		var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
		return id == null ? 0 : appealByType.getOrDefault(id, 0);
	}

	public int seatsUsed() {
		return guests.size();
	}

	/**
	 * The spread as of the last rescan: every dish a guest can eat.
	 */
	public List<BlockPos> food() {
		return food;
	}

	/**
	 * Every chair as of the last layout rescan.
	 */
	public List<BlockPos> seats() {
		return seats;
	}

	/**
	 * Bumped when the chair list changes; a guest compares it to notice her chair is gone.
	 */
	public int layoutVersion() {
		return layoutVersion;
	}

	/**
	 * The chair this guest gets, claiming it for her: her own while it survives, else the free chair
	 * nearest her.
	 * <p>
	 * <b>Null means there is nothing to give her</b> — every chair claimed or none at all. Callers ask
	 * whether a chair is hers rather than whether one exists: another guest's chair is never offered
	 * to her twice.
	 *
	 * @param guest who is asking, by id: her position is what "nearest" is nearest to
	 * @param hers  the chair she believes she has, or null. Advisory only — the answer comes from the
	 *              party's record
	 */
	@Nullable
	public BlockPos claimSeat(ServerLevel level, UUID guest, @Nullable BlockPos hers) {
		// Her own claim first, from the party's record: she records a chair only once sitting on
		// it, so an interrupted walk would otherwise leave the first one claimed for ever.
		for (var entry : claims.entrySet()) {
			if (!guest.equals(entry.getValue())) continue;
			if (seats.contains(entry.getKey())) return entry.getKey();
			claims.remove(entry.getKey());   // gone: the layout rescan has not caught up
			break;
		}
		// hers can only be stale: not granted by this party, or already pruned above
		if (hers != null) claims.remove(hers);
		var entity = level.getEntity(guest);
		BlockPos from = entity == null ? anchor : entity.blockPosition();
		BlockPos best = null;
		double bestDist = Double.MAX_VALUE;
		for (var pos : seats) {
			if (claims.containsKey(pos)) continue;
			// the list is stale, so a chair broken since would be handed out
			if (!PartyArea.isSeatState(level.getBlockState(pos))) continue;
			double dist = pos.distSqr(from);
			if (dist >= bestDist) continue;
			bestDist = dist;
			best = pos;
		}
		if (best == null) return null;
		claims.put(best, guest);
		dirty();
		return best;
	}

	/**
	 * Give up this guest's claim on any chair, because she is leaving or has been sent to
	 * look again. Without it the table could never fill.
	 */
	public void releaseSeat(UUID guest) {
		if (claims.values().removeIf(guest::equals)) dirty();
	}

	/**
	 * Whether the whole roster has been admitted.
	 */
	public boolean admitted() {
		return admitted >= roster.size();
	}

	/**
	 * How many of the roster are still to arrive.
	 */
	public int pending() {
		return Math.max(0, roster.size() - admitted);
	}

	/**
	 * The next character to admit, or null when the roster is exhausted — the two are the
	 * same question to the caller.
	 */
	@Nullable
	public EntityType<?> nextGuest() {
		return admitted < roster.size() ? roster.get(admitted) : null;
	}

	/**
	 * Mark one roster entry as dealt with, whether or not it produced a guest.
	 */
	public void admit() {
		if (admitted < roster.size()) {
			admitted++;
			dirty();
		}
	}

	/**
	 * Whether the spread has been gone for two rescans running. The debounce matters: one
	 * empty scan is a party in the moment between the last slice and the second course.
	 */
	public boolean spreadGone() {
		return emptyScans >= 2 && !aidPending;
	}

	/**
	 * When the last guest stood up to leave, or 0 while one is still sitting.
	 */
	public long closingAt() {
		return closingAt;
	}

	/**
	 * When the next gathering rocket is due, or 0 before the first guest sits.
	 */
	public long sparkAt() {
		return sparkAt;
	}

	/**
	 * Move the next gathering rocket. The clock belongs to {@link PartyTicker}; the party only
	 * keeps the time, so the gap survives a chunk unload the way the rest of the party does.
	 */
	public void sparkAt(long gameTime) {
		sparkAt = gameTime;
		dirty();
	}

	@Nullable
	public UUID helper() {
		return helper;
	}

	public void setHelper(@Nullable UUID helper) {
		this.helper = helper;
		dirty();
	}

	/**
	 * Whether Mystia is working this party. Cleared once she has dumped the leftovers.
	 */
	public boolean helperActive() {
		return helperActive;
	}

	public void setHelperActive(boolean active) {
		if (helperActive != active) {
			helperActive = active;
			dirty();
		}
	}

	/**
	 * Hunger still in Mystia's hands, which the spread's budget counts even though it is not on a
	 * grill yet. Kept here so the figure survives her chunk unloading.
	 */
	public int aidHunger() {
		return aidHunger;
	}

	/**
	 * Whether any promised food has not reached a grill yet. The party must not read an empty table
	 * as the spread being gone while Mystia is still carrying it.
	 */
	public boolean aidPending() {
		return aidPending;
	}

	/**
	 * One promised item reached a grill: move its hunger out of her hands and into the scanned spread.
	 */
	public void aidPlaced(int hunger) {
		if (hunger <= 0) return;
		aidHunger = Math.max(0, aidHunger - hunger);
		dirty();
	}

	/**
	 * Everything promised is either on a grill or has been dumped, so the spread may now be read as gone.
	 */
	public void aidDone() {
		if (aidPending || aidHunger != 0) {
			aidPending = false;
			aidHunger = 0;
			dirty();
		}
	}

	/**
	 * Bring the cached lists up to date from one walk of the party region. Server only: the sweep
	 * reads block entities and eats block states.
	 */
	public void refresh(ServerLevel level, long gameTime) {
		var at = anchor;
		if (at == null) return;
		if (gameTime - foodScannedAt < RESCAN) return;
		foodScannedAt = gameTime;
		// The whole region, not a box around the clicked table: the remaining-food check has to
		// see every dish the send's scan counted, and the chairs come from the same walk.
		var area = PartyArea.scan(level, at, GLModConfig.SERVER.partyScanDistance.get());
		boolean changed = false;
		var foundFood = area.food();
		if (!foundFood.equals(food)) changed = true;
		food.clear();
		food.addAll(foundFood);
		// two empty scans in a row end the party
		emptyScans = foundFood.isEmpty() ? emptyScans + 1 : 0;
		// the budget now tracks the same region the roster was drawn against
		var budget = 0;
		for (var pos : food) budget += PartyFoodValue.totalHunger(level, pos, level.getBlockState(pos));
		// promised but not yet placed food is still part of what the guests were drawn against
		budget += aidHunger;
		if (budget != hungerBudget) changed = true;
		hungerBudget = budget;

		var foundSeats = area.seats();
		// bumped on a change only, so a guest comparing it every tick is not woken
		// by a rebuild that found exactly what it found last time
		if (!foundSeats.equals(seats)) {
			layoutVersion++;
			changed = true;
		}
		seats.clear();
		seats.addAll(foundSeats);
		// A gone chair releases its claim; without this the claim outlives the
		// block and holds the party in GATHERING.
		int before = claims.size();
		claims.keySet().removeIf(seat -> !seats.contains(seat));
		if (claims.size() != before) {
			layoutVersion++;
			changed = true;
		}
		// Only when something moved: marking the chunk unsaved every twenty ticks would
		// queue it for a save on a timer for a rebuild that found the same room.
		if (changed) dirty();
	}

	/**
	 * Freeze the roster and open the party. Every rejection must happen before this.
	 */
	public void start(LevelChunk chunk, long gameTime, UUID host, BlockPos anchor,
					  List<EntityType<?>> roster, int hunger) {
		start(chunk, gameTime, host, anchor, roster, hunger, List.of(), List.of(), 0, false);
	}

	/**
	 * Freeze the roster, open the party, and seed the caches from the send's walk rather than
	 * sweeping again: the food and chairs the party runs on are the ones its plan counted.
	 */
	public void start(LevelChunk chunk, long gameTime, UUID host, BlockPos anchor,
					  List<EntityType<?>> roster, int hunger, List<BlockPos> food, List<BlockPos> seats) {
		start(chunk, gameTime, host, anchor, roster, hunger, food, seats, 0, false);
	}

	/**
	 * Freeze the roster, open the party, and seed the caches from the send's walk rather than
	 * sweeping again: the food and chairs the party runs on are the ones its plan counted.
	 * {@code aidHunger} is promised but not yet placed, and counts towards the budget.
	 */
	public void start(LevelChunk chunk, long gameTime, UUID host, BlockPos anchor,
					  List<EntityType<?>> roster, int hunger, List<BlockPos> food, List<BlockPos> seats,
					  int aidHunger, boolean aidPending) {
		this.owner = chunk;
		this.host = host;
		this.anchor = anchor.immutable();
		this.chunk = chunk.getPos();
		this.roster.clear();
		this.roster.addAll(roster);
		this.guests.clear();
		this.hungerBudget = hunger;
		this.hungerServed = 0;
		this.appealServed = 0;
		this.appealByType.clear();
		this.claims.clear();
		this.startedAt = gameTime;
		this.phase = Phase.GATHERING;
		this.admitted = 0;
		this.emptyScans = 0;
		this.closingAt = 0;
		this.sparkAt = 0;
		this.foodScannedAt = gameTime;
		this.food.clear();
		this.food.addAll(food);
		this.seats.clear();
		this.seats.addAll(seats);
		this.aidHunger = Math.max(0, aidHunger);
		this.aidPending = aidPending;
		this.helper = null;
		this.helperActive = aidPending;
		layoutVersion++;
		dirty();
	}

	public void addGuest(UUID id) {
		if (guests.add(id)) dirty();
	}

	public void removeGuest(UUID id) {
		if (guests.remove(id)) dirty();
	}

	public void setPhase(Phase phase) {
		if (this.phase != phase) {
			this.phase = phase;
			dirty();
		}
	}

	/**
	 * Move to CLOSING. The backstop is deliberately <b>not</b> stamped here: it starts when the
	 * last guest stands up ({@link #startClosingClock}), because a guest still sitting out her
	 * unseat wait is not a guest who cannot leave.
	 */
	public void close() {
		setPhase(Phase.CLOSING);
	}

	/**
	 * Stamp the backstop, once. Called when the last guest is off her chair: from there the party
	 * is only waiting on walks, and a guest who cannot finish one is a stuck guest.
	 */
	public void startClosingClock(long gameTime) {
		if (closingAt > 0) return;
		closingAt = gameTime;
		dirty();
	}

	/**
	 * Hunger actually consumed by the guests so far.
	 */
	public void serve(int hunger) {
		if (hunger > 0) {
			hungerServed += hunger;
			dirty();
		}
	}

	/**
	 * Hunger and appeal actually consumed by one serve, in their own units.
	 */
	public void serve(int hunger, int appeal) {
		if (hunger > 0) hungerServed += hunger;
		if (appeal > 0) appealServed += appeal;
		if (hunger > 0 || appeal > 0) dirty();
	}

	/**
	 * One guest's serve, credited to the party total and to her own character's tally.
	 */
	public void serve(int hunger, int appeal, EntityType<?> type) {
		serve(hunger, appeal);
		if (appeal > 0) {
			var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
			if (id != null) {
				appealByType.merge(id, appeal, Integer::sum);
				dirty();
			}
		}
	}

	/**
	 * Back to idle. The roster is kept so a command can still report on it.
	 */
	public void reset() {
		host = null;
		anchor = null;
		phase = Phase.IDLE;
		guests.clear();
		appealByType.clear();
		food.clear();
		seats.clear();
		aidHunger = 0;
		aidPending = false;
		helper = null;
		helperActive = false;
		claims.clear();
		admitted = 0;
		emptyScans = 0;
		closingAt = 0;
		sparkAt = 0;
		dirty();
	}

	/**
	 * The anchor, for a caller that has already established the party is live.
	 */
	public BlockPos liveAnchor() {
		if (anchor == null) throw new IllegalStateException("party is idle");
		return anchor;
	}

	private void dirty() {
		if (owner != null) owner.setUnsaved(true);
	}

	// --- lookup ---

	/**
	 * This chunk's party, or null if the chunk is not loaded. Never force-loads.
	 */
	@Nullable
	public static PartyAttachment of(ServerLevel level, ChunkPos pos) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
		return chunk == null ? null : of(chunk);
	}

	/**
	 * This chunk's party; for callers already holding the chunk, e.g. the off-thread chunk load event.
	 */
	public static PartyAttachment of(LevelChunk chunk) {
		var party = GLMeta.PARTY.type().getOrCreate(chunk);
		party.owner = chunk;
		return party;
	}

	/**
	 * The live party overlapping these chunks, or null. Unloaded chunks are skipped rather
	 * than loaded: a party only exists while its chunk is loaded.
	 */
	@Nullable
	public static PartyAttachment existing(ServerLevel level, ChunkPosRange range) {
		PartyAttachment found = null;
		for (var cpos : range.stream().toList()) {
			var party = of(level, cpos);
			if (party != null && party.active()) found = party;
		}
		return found;
	}

	/**
	 * The active party in the chunk containing this position, if there is one.
	 */
	@Nullable
	public static PartyAttachment at(ServerLevel level, BlockPos pos) {
		var party = of(level, new ChunkPos(pos));
		return party != null && party.active() ? party : null;
	}

	/**
	 * The active party within {@code radius} blocks. A party lives in the chunk holding the
	 * <b>centre of its food</b>, not of its anchor table, so asking "is there a party at this
	 * table?" needs the neighbourhood rather than one chunk.
	 */
	@Nullable
	public static PartyAttachment near(ServerLevel level, BlockPos pos, int radius) {
		var party = at(level, pos);
		if (party != null) return party;
		return existing(level, ChunkPosRange.ofOwner(pos, radius));
	}

}
