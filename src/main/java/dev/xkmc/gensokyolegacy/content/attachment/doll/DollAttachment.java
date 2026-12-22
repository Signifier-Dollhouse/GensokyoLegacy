package dev.xkmc.gensokyolegacy.content.attachment.doll;

import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackAccess;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackSection;
import dev.xkmc.gensokyolegacy.content.attachment.backpack.BackpackStorage;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import dev.xkmc.gensokyolegacy.content.entity.dolls.BaseDollEntity;
import dev.xkmc.gensokyolegacy.content.entity.dolls.ghost.GhostEntity;
import dev.xkmc.gensokyolegacy.content.entity.dolls.ghost.GhostPower;
import dev.xkmc.gensokyolegacy.content.entity.dolls.ghost.GhostVariant;
import dev.xkmc.gensokyolegacy.content.entity.dolls.ghost.StrayGhostEntity;
import dev.xkmc.gensokyolegacy.content.entity.foundation.DamageRefactorEntity.CombatData;
import dev.xkmc.gensokyolegacy.content.item.doll.DollItem;
import dev.xkmc.gensokyolegacy.init.GensokyoLegacy;
import dev.xkmc.gensokyolegacy.init.data.GLLang;
import dev.xkmc.gensokyolegacy.init.registrate.GLEntities;
import dev.xkmc.l2library.capability.player.PlayerCapabilityTemplate;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.l2serial.serialization.SerialClass.SerialField;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Player capability ledger: a doll is always exactly one of {entity + {@link DollData}, item, parked data}.
 * Entries whose {@link DollNature} forbids an item form are never converted, recalled or loaded out —
 * they are dropped instead (summon.md §3).
 *
 * @see "doc/design/doll/pairing.md"
 */
@SerialClass
public class DollAttachment extends PlayerCapabilityTemplate<DollAttachment> implements DollLedger {

	public static final Capability<DollAttachment> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

	/**
	 * A recorded restore position is trusted only inside this radius of the owner; beyond it the
	 * doll is restored near the owner instead (stale, tampered, or recorded before a long run).
	 */
	private static final double RESTORE_TRUST_RADIUS = 10.0;

	/**
	 * Maximum summoned dolls per player. Stored dolls (data, items) are uncapped —
	 * only materialized ones count.
	 */
	public static final int MAX_SUMMONED = 8;

	/**
	 * How close a stray must be for the glove recall to reach it: the glove's own target range, so
	 * the sweep matches what the holder can see. Strays further out wait for the idle rejoin.
	 */
	public static final double STRAY_RECALL_RANGE = 48.0;

	@SerialField
	private final Map<UUID, DollData> dolls = new LinkedHashMap<>();

	/**
	 * Player-facing command logic: volley / one-time / stop, iterative handoff,
	 * auto-heal, heal marks. Server-only command state lives here, never persisted.
	 */
	private final DollCommander commander = new DollCommander(this);

	@Override
	public DollCommander commands() {
		return commander;
	}

	/**
	 * Sidebar roster in ledger order, pushed via {@code DollRosterToClient}, never serialized.
	 * One field, both sides: the server's diff baseline and the client's last roster.
	 */
	private List<DollRosterToClient.Entry> roster = List.of();

	public List<DollRosterToClient.Entry> getRoster() {
		return roster;
	}

	public void setRoster(List<DollRosterToClient.Entry> roster) {
		this.roster = List.copyOf(roster);
	}

	@Override
	public Collection<DollData> dolls() {
		return dolls.values();
	}

	// ---------- queries ----------

	public DollData get(UUID uuid) {
		return dolls.get(uuid);
	}

	/**
	 * Summoned entries in ledger order. Server-side only: clients read the
	 * sidebar roster from the client {@code DollAttachment} instance instead.
	 */
	public List<DollData> summonedDolls() {
		List<DollData> out = new ArrayList<>();
		for (DollData data : dolls.values()) {
			if (data.isSummoned()) out.add(data);
		}
		return out;
	}

	@Nullable
	public DollData findSummoned(UUID uuid) {
		if (uuid == null) return null;
		DollData data = dolls.get(uuid);
		return data != null && data.isSummoned() ? data : null;
	}

	public void update(BaseDollEntity doll) {
		UUID uuid = doll.getUUID();
		DollData data = dolls.get(uuid);
		if (data == null || !data.isSummoned()) return;
		doll.writeValuesTo(data);
	}

	@Override
	@Nullable
	public DollData detach(UUID uuid) {
		if (uuid == null) return null;
		DollData data = dolls.get(uuid);
		if (data == null || !data.isSummoned()) return null;
		dolls.remove(uuid);
		return data;
	}

	@Override
	@Nullable
	public DollData drop(UUID uuid) {
		return uuid == null ? null : dolls.remove(uuid);
	}

	// ---------- item -> entity ----------
	// The ledger key is the entity's own game UUID, minted fresh per materialization: a cloned
	// spare summons an independent doll, findable via level().getEntity(uuid) (pairing.md §2.2).

	/**
	 * Summoned entries on this ledger.
	 */
	public int summonedCount() {
		int n = 0;
		for (DollData data : dolls.values()) {
			if (data.isSummoned()) n++;
		}
		return n;
	}

	public boolean summonCapped() {
		return summonedCount() >= MAX_SUMMONED;
	}

	/**
	 * Item -> entity. Broken (0-health) dolls stay items — repair them in an anvil
	 * with wool first. Respects the per-player summoned cap.
	 */
	public boolean summon(ServerPlayer player, ItemStack stack, Vec3 pos) {
		DollData data = DollData.fromItemData(stack, pos, player.level().dimension().location(), player.getYRot());
		if (data.getHealth() <= 0 || summonCapped()) return false;
		data.state = DollState.SUMMONED;
		return doSummon(player, data, null);
	}

	// ---------- entity -> item (atomic) ----------

	public boolean itemize(ServerPlayer player, BaseDollEntity doll) {
		UUID uuid = doll.getUUID();
		DollData data = dolls.get(uuid);
		if (data == null || !data.isSummoned()) return false;
		// a summon's kind has no item form, so there is nothing here to convert it into
		if (!data.getNature().itemizable()) return false;
		if (!hasSlotFor(player)) {
			player.displayClientMessage(GLLang.Doll.NO_SPACE.get(), true);
			return false;
		}
		doll.writeValuesTo(data);
		ItemStack stack = DollItem.makeItem(data);
		dolls.remove(uuid);
		if (!BackpackAccess.insertDoll(player, stack)) {
			if (player.getMainHandItem().isEmpty())
				player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			else player.getInventory().placeItemBackInInventory(stack);
		}
		doll.discard();
		return true;
	}

	// ---------- entity -> parked data ----------

	public boolean park(ServerPlayer player, BaseDollEntity doll, DollState intent) {
		if (intent == DollState.SUMMONED) return false;
		UUID uuid = doll.getUUID();
		DollData data = dolls.get(uuid);
		if (data == null || !data.isSummoned()) return false;
		// STORED means "wants to be an item", which a summon never does; TEMP still does,
		// since it only means "wants to be an entity again"
		if (intent == DollState.STORED && !data.getNature().itemizable()) return false;
		doll.writeValuesTo(data);
		data.state = intent;
		if (doll.level() instanceof ServerLevel sl) data.lastUpdate = sl.getGameTime();
		doll.discard();
		return true;
	}

	/**
	 * Stray rejoin (control.md §5.4a): an aborted suicide dive is not a death, so the detached
	 * entry goes back parked TEMP, health and gear untouched, and the stray is discarded rather
	 * than killed so no death drop fires. False unless stray, alive, and its key is free.
	 */
	public boolean rejoin(BaseDollEntity doll) {
		StrayHost stray = doll.strayHost();
		if (stray == null || doll.isDeadOrDying()) return false;
		DollData data = stray.data();
		if (data == null || data.uuid == null || data.type == null) return false;
		if (dolls.containsKey(data.uuid)) return false;
		stray.take();
		doll.setStrayHost(null);
		doll.writeValuesTo(data);
		data.state = DollState.TEMP;
		dolls.put(data.uuid, data);
		doll.discard();
		return true;
	}

	// ---------- glove mass operations ----------

	/**
	 * Any doll currently summoned on this ledger.
	 */
	public boolean hasSummoned() {
		for (var data : dolls.values()) {
			if (data.isSummoned()) return true;
		}
		return false;
	}

	/**
	 * Glove summon-all: every parked entry (STORED promoted to TEMP) plus every doll item in a
	 * worn backpack's doll section, then in the inventory, in a ring around the owner. No ledger
	 * cap: as much as possible means everything. Returns the dolls summoned.
	 */
	public int summonAll(ServerPlayer player) {
		int n = 0;
		for (var data : new ArrayList<>(dolls.values())) {
			if (summonCapped()) break;
			if (data.isSummoned() || data.type == null) continue;
			if (data.state == DollState.STORED) data.state = DollState.TEMP;
			if (data.state == DollState.TEMP && trySummon(player, data)) n++;
		}
		for (BackpackStorage st : BackpackAccess.carried(player)) {
			for (int i = 0; i < BackpackSection.DOLL.size && !summonCapped(); i++) {
				ItemStack stack = st.get(BackpackSection.DOLL, i);
				if (stack.isEmpty() || !(stack.getItem() instanceof DollItem)) continue;
				if (!summon(player, stack, summonPos(player, n))) continue;
				stack.shrink(1);
				st.set(BackpackSection.DOLL, i, stack.isEmpty() ? ItemStack.EMPTY : stack);
				n++;
			}
			if (summonCapped()) break;
		}
		var inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (summonCapped()) break;
			ItemStack stack = inv.getItem(i);
			if (stack.isEmpty() || !(stack.getItem() instanceof DollItem)) continue;
			if (summon(player, stack, summonPos(player, n))) {
				stack.shrink(1);
				inv.setItem(i, stack);
				n++;
			}
		}
		return n;
	}

	private static Vec3 summonPos(ServerPlayer player, int index) {
		double a = (index * 2 * Math.PI) / 16;
		return player.position().add(Math.cos(a) * 1.5, 1, Math.sin(a) * 1.5);
	}

	/**
	 * Glove recall for strays (control.md §5.4a): itemize every stray within {@code range} blocks,
	 * as recalling a summoned one does. A stray holds no entry, so this scans loaded entities; a
	 * full inventory stops the sweep. Returns the dolls itemized.
	 */
	public int recallStrays(ServerPlayer player, double range) {
		AABB box = player.getBoundingBox().inflate(range);
		List<Entity> strays = player.level().getEntities(player, box,
				e -> e instanceof BaseDollEntity doll && doll.isStray() && doll.isOwner(player));
		int n = 0;
		for (var e : strays) {
			if (!hasSlotFor(player)) {
				player.displayClientMessage(GLLang.Doll.NO_SPACE.get(), true);
				break;
			}
			if (itemizeStray(player, (BaseDollEntity) e)) n++;
		}
		return n;
	}

	/**
	 * Stray counterpart of {@link #itemize}: the detached entry rides a fresh doll item into the
	 * inventory and the stray is discarded; the caller's slot check is the only gate.
	 */
	private boolean itemizeStray(ServerPlayer player, BaseDollEntity doll) {
		StrayHost stray = doll.strayHost();
		if (stray == null || doll.isDeadOrDying()) return false;
		DollData data = stray.data();
		// asked before the one-shot take: a refused sweep must not spend a summon's entry
		if (data == null || !data.getNature().itemizable()) return false;
		stray.take();
		doll.setStrayHost(null);
		doll.writeValuesTo(data);
		ItemStack stack = DollItem.makeItem(data);
		if (!BackpackAccess.insertDoll(player, stack))
			player.getInventory().placeItemBackInInventory(stack);
		doll.discard();
		return true;
	}

	/**
	 * Glove recall-all: itemize every reachable summoned doll, parking to STORED when the inventory
	 * is full, then fold all TEMP into STORED. Strays within {@link #STRAY_RECALL_RANGE} ride the
	 * same sweep. Player-ledger only. Entries whose nature forbids recall are skipped whole — they
	 * are neither itemized nor parked, and their TEMP stays TEMP. Returns {itemized, parked}.
	 */
	public int[] recallAll(ServerPlayer player) {
		int itemized = recallStrays(player, STRAY_RECALL_RANGE), parked = 0;
		for (var data : new ArrayList<>(dolls.values())) {
			if (!data.isSummoned() || data.uuid == null || !data.getNature().recallable()) continue;
			ServerLevel level = getLevel(player, data);
			if (!(level != null && level.getEntity(data.uuid) instanceof BaseDollEntity doll)) continue;
			if (itemize(player, doll)) itemized++;
			else if (park(player, doll, DollState.STORED)) parked++;
		}
		for (var data : dolls.values()) {
			if (data.state == DollState.TEMP && data.getNature().itemizable()) data.state = DollState.STORED;
		}
		return new int[]{itemized, parked};
	}

	// ---------- deferred transitions ----------

	public boolean tryItemize(ServerPlayer player, DollData data) {
		if (data.state != DollState.STORED || data.type == null) return false;
		// nothing to become: a summon parked STORED is dropped rather than retried forever,
		// so the invariant holds here and not only at the two producers that set STORED
		if (!data.getNature().itemizable()) return drop(data.uuid) != null;
		ItemStack stack = DollItem.makeItem(data);
		if (!hasSlotFor(player)) return false;
		dolls.remove(data.uuid);
		if (!BackpackAccess.insertDoll(player, stack))
			player.getInventory().placeItemBackInInventory(stack);
		return true;
	}

	public boolean trySummon(ServerPlayer player, DollData data) {
		if (data.state != DollState.TEMP || data.type == null) return false;
		if (summonCapped()) return false;
		if (data.getHealth() <= 0) {
			data.state = DollState.STORED;
			return tryItemize(player, data);
		}
		Vec3 target = getSpawnTarget(player, data);
		if (target == null) return false;
		data.position = target;
		data.state = DollState.SUMMONED;
		if (!doSummon(player, data, data.uuid)) {
			data.state = DollState.TEMP;
			return false;
		}
		return true;
	}

	// ---------- lifecycle ----------

	public void restore(ServerPlayer player) {
		for (var data : new ArrayList<>(dolls.values())) {
			if (data.state == DollState.STORED) tryItemize(player, data);
			else if (data.state == DollState.TEMP) trySummon(player, data);
		}
	}

	public void onLogout(ServerPlayer player) {
		parkAll(player);
	}

	public void onPlayerDeath(ServerPlayer player) {
		parkAll(player);
	}

	// ---------- tick ----------

	@Override
	public void tick() {
		if (player.level().isClientSide()) return;
		if (!(player instanceof ServerPlayer sp)) return;
		for (var data : new ArrayList<>(dolls.values())) {
			switch (data.state) {
				case STORED -> tryItemize(sp, data);
				case TEMP -> trySummon(sp, data);
				case SUMMONED -> tickSummoned(sp, data);
			}
		}
		commander.tick(sp);
		maybePushRoster(sp);
	}

	/**
	 * Sidebar roster push (glove.md §2c): rebuild in ledger order, send {@code DollRosterToClient}
	 * only on a change, and restamp each live entry's formation slot for the follow goal.
	 */
	private void maybePushRoster(ServerPlayer player) {
		var built = commander.roster(player);
		ArrayList<DollRosterToClient.Entry> next = new ArrayList<>(built.size());
		for (DollCommander.RosterEntry entry : built) {
			next.add(new DollRosterToClient.Entry(entry.entityId(), entry.uuid()));
		}
		if (!next.equals(roster)) {
			setRoster(next);
			GensokyoLegacy.HANDLER.toClientPlayer(new DollRosterToClient(next), player);
		}
	}

	// ---------- internals ----------

	private void parkAll(ServerPlayer player) {
		for (var data : new ArrayList<>(dolls.values())) {
			if (!data.isSummoned()) continue;
			ServerLevel level = getLevel(player, data);
			if (level != null && level.getEntity(data.uuid) instanceof BaseDollEntity doll) {
				doll.writeValuesTo(data);
				doll.discard();
			}
			// entity not reachable: dolls are never chunk-serialized (entity.md §5), so an
			// unloaded doll is gone, not pending on disk — flip to TEMP safely.
			data.state = DollState.TEMP;
		}
	}

	/**
	 * SUMMONED watchdog: a dead entry is STORED and never re-summoned, or dropped outright when it
	 * has no item form to repair; an entry that no longer matches reality, or a doll past
	 * {@link #PULLBACK_DISTANCE} from its owner, is parked TEMP and resummoned near the owner on
	 * the next tick.
	 */
	private void tickSummoned(ServerPlayer player, DollData data) {
		ServerLevel level = getLevel(player, data);
		if (level == null) {
			data.state = DollState.TEMP;
			return;
		}
		if (data.getHealth() <= 0) {
			// a summon that dies is simply gone: there is no broken item to hand back
			if (data.getNature().itemizable()) data.state = DollState.STORED;
			else dolls.remove(data.uuid);
			if (level.getEntity(data.uuid) instanceof BaseDollEntity corpse) {
				corpse.discard();
			}
			return;
		}
		Entity e = level.getEntity(data.uuid);
		if (e instanceof BaseDollEntity doll) {
			if (!matches(doll, player, data)) {
				GensokyoLegacy.LOGGER.debug(GLLang.Doll.RESYNC_TAMPERED.get().getString());
				doll.discard();
				data.state = DollState.TEMP;
			} else if (doll.level() == player.level() && doll.distanceTo(player) >= PULLBACK_DISTANCE) {
				doll.writeValuesTo(data);
				doll.discard();
				data.state = DollState.TEMP;
			}
		} else {
			GensokyoLegacy.LOGGER.debug(GLLang.Doll.RESYNC_MISSING.get().getString());
			data.state = DollState.TEMP;
		}
	}

	private boolean matches(BaseDollEntity doll, Player owner, DollData data) {
		return data.type != null && data.type.equals(doll.getDollTypeId()) && doll.isOwner(owner);
	}

	private boolean hasSlotFor(ServerPlayer player) {
		return player.getAbilities().instabuild || player.getInventory().getFreeSlot() >= 0
				|| BackpackAccess.hasDollSpace(player);
	}

	@Nullable
	ServerLevel getLevel(ServerPlayer player, DollData data) {
		if (data.dimension == null) return null;
		return player.serverLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, data.dimension));
	}

	@Nullable
	private Vec3 getSpawnTarget(ServerPlayer player, DollData data) {
		if (data.dimension != null && data.dimension.equals(player.level().dimension().location()) && data.position != null) {
			BlockPos pos = BlockPos.containing(data.position);
			// trusted only inside the owner's circle; farther out it is stale or tampered
			if (player.serverLevel().isLoaded(pos) && data.position.distanceTo(player.position()) <= RESTORE_TRUST_RADIUS) {
				return data.position;
			}
		}
		return player.position().add(0, 1, 0);
	}

	/**
	 * Bone-flute binding: turns a wild ghost into an owned one. The ledger entry is created first,
	 * then the stray is discarded only after materialization succeeded, so a failed bind leaves the
	 * wild ghost in place.
	 */
	public boolean adopt(ServerPlayer player, StrayGhostEntity stray) {
		if (summonCapped() || stray.isRemoved() || !stray.isAlive()) return false;
		DollData data = new DollData();
		data.type = GhostEntity.TYPE;
		data.state = DollState.SUMMONED;
		data.dimension = stray.level().dimension().location();
		data.position = stray.position();
		data.yRot = stray.getYRot();
		data.combat = new CombatData(stray.getHealth(), 0);
		data.variant = stray.getVariant().ordinal();
		data.power = stray.getPower();
		data.customName = stray.getCustomName();
		if (!doSummon(player, data, null)) return false;
		stray.discard();
		return true;
	}

	/**
	 * Bone-flute release: spawns the wild counterpart first, then removes the owned ghost and its
	 * entry. A failed spawn keeps the ghost owned.
	 */
	public boolean release(ServerPlayer player, GhostEntity ghost) {
		if (!ghost.isOwner(player)) return false;
		if (!ghost.getVariant().handler.releasable()) return false;
		DollData data = dolls.get(ghost.getUUID());
		if (data == null || !data.isSummoned() || !GhostEntity.TYPE.equals(data.type)) return false;
		if (data.getHealth() <= 0 || !(ghost.level() instanceof ServerLevel level)) return false;
		StrayGhostEntity stray = new StrayGhostEntity(GLEntities.STRAY_GHOST.get(), level);
		stray.moveTo(ghost.getX(), ghost.getY(), ghost.getZ(), ghost.getYRot(), ghost.getXRot());
		stray.setVariant(ghost.getVariant());
		stray.setPower(ghost.getPower());
		stray.setHealth(Math.min(data.getHealth(), stray.getMaxHealth()));
		stray.setCustomName(ghost.getCustomName());
		stray.setPersistenceRequired();
		if (!level.addFreshEntity(stray)) {
			stray.discard();
			return false;
		}
		ghost.discard();
		dolls.remove(ghost.getUUID());
		return true;
	}

	// ---- spawn + register: the entry is inserted BEFORE addFreshEntity, so the entity's join-level
	// inverse check finds its SUMMONED entry; oldKey, when set, re-keys to the new entity's uuid.

	/**
	 * Yuyuko fan binding: a summoned ghost of the given type at full power, near the player.
	 */
	public boolean summonGhost(ServerPlayer player, GhostVariant variant, Vec3 pos) {
		if (summonCapped()) return false;
		DollData data = new DollData();
		data.type = GhostEntity.TYPE;
		data.state = DollState.SUMMONED;
		data.dimension = player.level().dimension().location();
		data.position = pos;
		data.yRot = player.getYRot();
		data.combat = new CombatData(BaseDollEntity.DEFAULT_MAX_HEALTH, 0);
		data.variant = variant.ordinal();
		data.power = GhostPower.MAX;
		return doSummon(player, data, null);
	}

	/**
	 * Yuyuko fan absorption: takes the owned ghost out of the ledger without spawning a wild one.
	 */
	public boolean absorb(ServerPlayer player, GhostEntity ghost) {
		if (!ghost.isOwner(player)) return false;
		DollData data = dolls.get(ghost.getUUID());
		if (data == null || !data.isSummoned() || !GhostEntity.TYPE.equals(data.type)) return false;
		ghost.discard();
		dolls.remove(ghost.getUUID());
		return true;
	}

	/**
	 * The summoned ghost of {@code variant} with the least power, or null when none is loaded in
	 * the owner's level. A full ghost is still returned: the fan must not add a second one.
	 */
	@Nullable
	public GhostEntity findSummonedGhost(ServerPlayer player, GhostVariant variant) {
		GhostEntity best = null;
		for (DollData data : dolls.values()) {
			if (!data.isSummoned() || !GhostEntity.TYPE.equals(data.type)) continue;
			if (data.variant != variant.ordinal()) continue;
			if (!(player.serverLevel().getEntity(data.uuid) instanceof GhostEntity ghost)) continue;
			if (!ghost.isAlive() || !ghost.isOwner(player)) continue;
			if (best == null || ghost.getPower() < best.getPower()) best = ghost;
		}
		return best;
	}

	/**
	 * Every loaded ghost this player has summoned, as a snapshot: the caller may absorb or release
	 * them while iterating.
	 */
	public List<GhostEntity> summonedGhosts(ServerPlayer player) {
		List<GhostEntity> ans = new ArrayList<>();
		for (DollData data : dolls.values()) {
			if (!data.isSummoned() || !GhostEntity.TYPE.equals(data.type)) continue;
			if (!(player.serverLevel().getEntity(data.uuid) instanceof GhostEntity ghost)) continue;
			if (ghost.isAlive() && ghost.isOwner(player)) ans.add(ghost);
		}
		return ans;
	}

	private boolean doSummon(ServerPlayer player, DollData data, @Nullable UUID oldKey) {
		BaseDollEntity doll = DollSpawn.materialize(player.serverLevel(), player, data);
		if (doll == null) return false;
		if (oldKey != null) dolls.remove(oldKey);
		dolls.put(data.uuid, data);
		player.serverLevel().addFreshEntity(doll);
		return true;
	}

}