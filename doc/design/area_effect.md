# Area Effect System — Implementation & Usage Guide

This document reflects the current implementation in `content/attachment/area` (`ServerLevel` + `LevelChunk` capabilities via `l2core` `AttReg`). Typical `R ≤ 8` (`17×17=289` chunks per effect); larger ranges use a different system.

## 1. Components

| Class | File | Role |
|---|---|---|
| `ChunkPosRange` | `area/ChunkPosRange.java` | `record(int minCX, minCZ, maxCX, maxCZ)` — no `@SerialClass` needed for records. `contains(ChunkPos)`, `stream()`, `forEach`, `chunkCount()`, factories `ofChunks/ofRadius/ofOwner/ofBlocks/ofBoundingBox`. |
| `EffectData` | `area/EffectData.java` | `@SerialClass abstract class` — `isOwnerStillValid(ServerLevel,BlockPos,BlockState)` default `!isAir()`, `getClientVisual(Player)` default empty. Subclasses `@SerialClass` (e.g., `SealingEffectData`). `TagCodec` handles inheritance when field handle `EffectData` is `@SerialClass`. |
| `AreaEffectEntry` | `area/AreaEffectEntry.java` | `@SerialClass` — `@SerialField UUID id, BlockPos ownerPos, ChunkPosRange range, EffectData data, long createdGameTime`. Transient `Map<UUID,Integer> trackingCounts` (player `UUID` → tracked chunk count, not serialized) with `incrementTracking(ServerPlayer)→bool first`, `decrementTracking→bool last`, `getTrackingPlayers()`, `sync(ServerLevel)`, `cleanupPlayers(ServerLevel)`, `isOwnerValid(ServerLevel)`. |
| `LevelAreaAttachment` | `area/LevelAreaAttachment.java` | `GeneralCapabilityTemplate<Level>` — `@SerialField Map<UUID,AreaEffectEntry> byId` + `@SerialField Map<BlockPos,UUID> byOwner` (owner block pos → owned effect `UUID`, one per block; so an owner block can find/remove its entry without iterating `byId`; maintained by `addEntry`/`removeEntry`/`tickValidation`) + `Map<String,List<UUID>> pending` (hex `Long.toHexString(ChunkPos.toLong())` → `List<UUID>`, coalesced per chunk, discarded as unit). Transient `lastPendingFlushTick`. `tickValidation` `O(M/100)` per tick via `floorMod(id.hashCode(),100)==tick%100`: per-bucket entries run `cleanupPlayers` + re-`byOwner.put(ownerPos,id)` (repairs legacy entries with no mapping); every 100 ticks stale `byOwner` ids missing from `byId` are dropped; owner `getChunkNow` check drives `removeEntry` (REMOVE to trackers). `tickPendingFlush` every 5s if `P>10` drains loaded chunks only (`getChunkNow`), never forces a load. |
| `ChunkAreaAttachment` | `area/ChunkAreaAttachment.java` | `GeneralCapabilityTemplate<LevelChunk>` — `@SerialField Set<UUID> effectIds` + transient `cachedTick/Resolved/cacheValid` (no `transient` keyword). Pure data; logic lives in holder. |
| `AreaChunkHolder` | `area/AreaChunkHolder.java` | `record(ServerLevel level, ChunkPos pos, LevelChunk chunk, ChunkAreaAttachment attachment)` — **main interface**. Factories `of(ServerLevel,ChunkPos)` nullable (`getChunkNow` → `null` if not loaded, via `GLMeta.CHUNK_EFFECT.type().getOrCreate`) and `of(ServerLevel,LevelChunk)`. `addId/removeId` (invalidate cache + `setUnsaved`), `getAffecting()` `O(k)` with per-tick cache and stale prune (`byId` check + `removeAll`). Always requires `ServerLevel`. |
| `AreaEffectManager` | `area/AreaEffectManager.java` | Facade — `add/remove/removeOwner/getAffecting/tickValidation/tickPendingFlush/onTrack/onUntrack`. `add` (one effect per owner block, replacing any previous effect at `ownerPos`), `remove`/`removeOwner` route through the single notifying removal path in `LevelAreaAttachment.removeEntry` (index cleanup + REMOVE to trackers). Uses `GLMeta.LEVEL_EFFECT/CHUNK_EFFECT.type().getOrCreate` (not `chunk.getData`). `getAffecting` never forces load (`holder` nullable). |
| `AreaEffectSyncPacket` | `area/AreaEffectSyncPacket.java` | `record(Action,UUID,AreaEffectEntry) implements SerialPacketBase` — `ADD/UPDATE/REMOVE`, no `@SerialClass` (records handled directly). Via `GensokyoLegacy.HANDLER` `PLAY_TO_CLIENT`. |
| `ClientAreaEffectTracker` | `area/ClientAreaEffectTracker.java` | Client `Map<UUID,AreaEffectEntry> TRACKED`, `onSync`, `getTracked`, `getAffecting(BlockPos)` filter, `clear()`. |
| `AreaEffectVisual` | `area/AreaEffectVisual.java` | `record(texture, r,g,b,a, speed, walls, top, bottom)` — one render pass over an entry's chunk range. Supplied by `EffectData.getClientVisual`. |
| `RegionBorderVisual` | `area/RegionBorderVisual.java` | package-private `record(range, visual)` — one entry's contribution to one pass. |
| `AreaEffectRenderer` | `area/AreaEffectRenderer.java` | Client-only. Groups visuals by texture into passes, frustum-culls each region, draws walls/top/bottom as translucent tiled quads (see §3). |
| `GLMetaEventHandlers` | `event/GLMetaEventHandlers.java` | `LevelTickEvent.Post` → `tickValidation` + `tickPendingFlush`; `ChunkEvent.Load` → pending drain `holder.addId`; `ChunkWatchEvent.Watch/UnWatch` → `onTrack`/`onUntrack`. |
| `GLClientEventHandlers` | `event/GLClientEventHandlers.java` | `Dist.CLIENT` `ClientPlayerNetworkEvent.LoggingOut` + `LevelEvent.Unload` (client) → `clear()`; `RenderLevelStageEvent.AFTER_ENTITIES` → `AreaEffectRenderer.onRenderLevel`. |
| `GLMeta` | `init/registrate/GLMeta.java:74` | `LEVEL_EFFECT: CapVal<Level, LevelAreaAttachment>` `level_area` + `CHUNK_EFFECT: CapVal<LevelChunk, ChunkAreaAttachment>` `chunk_area`. |

## 2. Workflows

### Add
```
AreaEffectManager.add(level, ownerPos, ChunkPosRange.ofOwner(ownerPos, R), data) -> UUID
  - create entry(UUID.randomUUID(), ownerPos, range, data, gameTime)
  - addEntry(level, entry)   // one effect per owner block: remove any previous effect at ownerPos (REMOVE to its trackers), then byId.put(id,entry) + byOwner.put(ownerPos,id)
  - fan-out N≤289: for each ChunkPos in range
      chunk = level.getChunkSource().getChunkNow(x,z) // loaded only, never blocks or generates
      if chunk != null AreaChunkHolder.of(level,chunk).addId(uuid)
      else pending.computeIfAbsent(hex,->new ArrayList).add(uuid)
  - for each ServerPlayer in level.players()
      count = #{ (x,z) in range | player.getChunkTrackingView().contains(x,z) } // O(1) cheap view check
      if count>0 { entry.trackingCounts.put(playerUUID,count); send ADD }
```
`O(P*N)` with cheap `contains`, `P` players, `N≤289`. The two guards at the top of `add` (owner chunk loaded, ≤1024 chunks) are currently empty blocks — both are caller responsibilities.

### Remove
```
AreaEffectManager.remove(level, uuid) -> bool
  entry = removeEntry(level, uuid)  // single removal path: byId/byOwner index cleanup
   + REMOVE sent to every tracking player + trackingCounts.clear()
  if entry == null return false
  // no chunk/pending scan — pending stale skipped via byId.containsKey at flush, chunk stale pruned at next getAffecting
```
`O(T)` where `T=tracking players` (typically 0-3), `O(1)` plus lazy. Also used by `tickValidation`
auto-removal and by the one-effect-per-owner-block replacement on add — every removal notifies
all currently-tracking players.

### Remove the effect of an owner block (no iteration)
```
AreaEffectManager.removeOwner(level, ownerPos)  // O(1) via byOwner index, plus O(T) tracking notify
  id = byOwner.get(ownerPos); if(id!=null) remove(level, id)
```
Replaces the old `byId.values().removeIf(e -> e.ownerPos.equals(pos) && ...)` scan. Call from
`onReplaced`/`onRemove`/`setRemoved`. `byOwner` is `@SerialField` (one `UUID` per owner block) and
maintained on every add/remove (including `tickValidation` auto-removal and add-time replacement),
so it stays in sync with `byId` across save/load.

### Fetch (server, chunk-granular)
```
AreaChunkHolder.of(level, pos) // nullable, no force
  if null return List.of()
  holder.getAffecting() // O(k) miss (k=effects for this chunk 0-3) + stale prune, O(1) hit via cachedTick==gameTime
```
Always via holder; never `level.getChunk(pos)` that forces load.

### Pending flush
*Primary:* `ChunkEvent.Load` → `pending.remove(hex)` → `holder.addId` per `UUID` where `byId.containsKey` (stale skipped), whole list discarded.
*Fallback:* `tickPendingFlush` every 5s (`lastPendingFlushTick`) if `pending.size()>10`:
```
snapshot = copy(pending.keySet())
for key in snapshot
  posLong = parseUnsignedLong(key,16); cpos = new ChunkPos(posLong)
  if (getChunkNow(cpos) == null) continue // still unloaded: leave for ChunkEvent.Load, never force a load
  pendingIds = pending.remove(key); holder = of(level,cpos); for uid in pendingIds if(byId.containsKey) holder.addId(uid);
```

### Owner validation
Spread `O(M/100)` per tick: `tick = gameTime %100`, `bucket = floorMod(entry.id.hashCode(),100)`; each entry is touched only on its bucket tick. In its bucket:
- `entry.cleanupPlayers(level)` — drop offline tracking `UUID`s (`getPlayer==null`).
- `byOwner.put(entry.ownerPos, entry.id)` — (re)index the owner mapping, repairing entries that have no `byOwner` entry (legacy saves).
- `getChunkNow(ownerPos)` null → skip; else `entry.isOwnerValid` → collect toRemove → `removeEntry(level, id)` (index cleanup + `REMOVE` to `trackingPlayers` + clear).

Every 100 ticks (`tick % 100 == 0`), stale `byOwner` entries whose id is gone from `byId` (data corruption / legacy leftovers) are dropped via `byOwner.entrySet().removeIf(...)`. So `byOwner` is both self-healing and corruption-resilient.

### Sync (track/untrack)
* `TRACK chunk C by P` (`ChunkWatchEvent.Watch`): iterate `byId`, keep `entry.range.contains(C)` (`O(M)` int compares); `incrementTracking(P)` (0→1) → `ADD`.
* `UNTRACK`: same range scan, `decrementTracking(P)` → `REMOVE` only when last chunk (`count 1→0`). Counter fixes “untracking any chunk untracks effect” bug.
* Both directions match on `range`, not on the chunk index: the unwatched chunk is usually already gone, and a loaded chunk's index can still lack ids that sit in `pending`, so an index-based decrement would miss and leave the count above 0 (no `REMOVE`, and no re-`ADD` on a later watch). The chunk index stays only for `getAffecting` queries.
* `UPDATE` data-only, range immutable (`REMOVE`+`ADD` for range change): `entry.data = newData; entry.sync(level)` → `UPDATE` to `trackingCounts.keySet()`.

## 3. Client rendering

`EffectData.getClientVisual(viewer)` decides what an entry looks like, per viewer and per frame, so
one entry can take part in several render passes and the same entry can be invisible to some
viewers. `AreaEffectRenderer.onRenderLevel` runs at `RenderLevelStageEvent.AFTER_ENTITIES` and:

- groups every tracked entry's visuals by texture — one `BufferBuilder` and one draw per texture;
- frustum-culls each region (the chunk range as a build-height AABB) before building any buffer, and
  skips a pass with no visible region entirely;
- draws the faces a visual asks for (`walls`/`top`/`bottom`) over the full build height, as
  translucent `POSITION_TEX_COLOR` quads, camera-relative;
- tiles UVs every 16 blocks with `GL_REPEAT` wrap, so quads larger than the texture repeat;
- offsets V by `speed * (gameTime + partialTick) / 20` on walls, flipping U on the negative X/Z sides
  so neighbouring walls read the same from inside.

`AreaEffectRenderer.renderOwnerHighlight` draws a white box around every tracked entry's `ownerPos`
at `AFTER_BLOCK_ENTITIES`, gated on the viewer wearing strange glasses. It is separate from
`getClientVisual`, so an owner is marked even when its payload draws nothing.

See `doc/design/item/barriers.md` §8 for the sealing pot's concrete visuals.

## 4. Usage Guide

### Define a payload
```java
@SerialClass
public class MyAuraData extends EffectData {
    @SerialField public int strength;
    @SerialField public int color;
    public MyAuraData() {}
    public MyAuraData(int strength, int color) { this.strength = strength; this.color = color; }
    @Override public boolean isOwnerStillValid(ServerLevel level, BlockPos pos, BlockState state) {
        return state.is(MyBlocks.AURA_BLOCK.get()) && level.getBlockEntity(pos) instanceof AuraBlockEntity;
    }
}
```

### Add an effect (server, owner chunk must be loaded)
```java
ServerLevel level = (ServerLevel) player.level();
BlockPos ownerPos = blockEntity.getBlockPos(); // must be loaded
ChunkPosRange range = ChunkPosRange.ofOwner(ownerPos, 4); // R=4 → 9x9=81 chunks
EffectData data = new MyAuraData(5, 0xFF0000);
UUID id = AreaEffectManager.add(level, ownerPos, range, data);
// id can be stored in BlockEntity for later remove/update
```

### Query affecting effects (server, no force load)
```java
// via holder — preferred
AreaChunkHolder holder = AreaChunkHolder.of(level, new ChunkPos(pos));
if (holder != null) {
    List<AreaEffectEntry> affecting = holder.getAffecting();
    for (AreaEffectEntry e : affecting) { /* use e.data, e.ownerPos */ }
}
// or via manager
List<AreaEffectEntry> list = AreaEffectManager.getAffecting(level, new ChunkPos(pos));
List<AreaEffectEntry> list2 = AreaEffectManager.getAffecting(level, blockPos);
// client side
List<AreaEffectEntry> clientList = ClientAreaEffectTracker.getAffecting(blockPos);
```

### Update data (range immutable)
```java
AreaEffectEntry entry = AreaEffectManager.get(level, id);
if (entry != null) {
    entry.data = new MyAuraData(10, 0x00FF00);
    entry.sync(level); // sends UPDATE to tracking players via entry's UUID-keyed counts
}
```

### Remove
```java
AreaEffectManager.remove(level, id); // O(1), pending lazily skipped, chunk pruned on next getAffecting
// or on owner block break, let tickValidation auto-remove within ≤100 ticks (5s bucket) as fallback;
// for instant, call AreaEffectManager.removeOwner(level, pos) from Block.onRemove / BlockEntity.setRemoved
```

### Owner block removal fallback
Tick `O(M/100)` per tick handles missed `onRemove` (explosion, `/setblock`). No extra code needed, but for instant feedback call `removeOwner` in your block:
```java
@Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
    if (!state.is(newState.getBlock()) && level instanceof ServerLevel sl) {
        AreaEffectManager.removeOwner(sl, pos); // O(1) via byOwner index, no iteration over all effects
    }
    super.onRemove(state, level, pos, newState, moved);
}
```

## 5. Performance

* **Add** `O(P*N)` cheap `contains` checks, `N≤289` (plus `O(T_prev)` when replacing an existing entry at the owner block). **Remove** `O(T)`; owner-block `removeOwner` `O(1)` via `byOwner` index. **Fetch** `O(k)` miss / `O(1)` hit. **Validation** `O(M/100)`/tick (owner check + `cleanupPlayers` + `byOwner.put` per bucketed entry; every 5s also `O(M)` stale-`byOwner` scrub), **pending** `ChunkEvent.Load` `O(L)` per chunk + 5s bulge `O(P)` only if `P>10`. **Track/UNTrack** `O(M)` range tests per event (`M` = effects in the level, dozens; one event per chunk entering/leaving view). Memory `effectIds` small, `byOwner` `O(M)` pos-keyed `UUID`s, `pending` short-lived hex strings, `trackingCounts` `O(M*players)` transient `UUID` keys (offline cleaned per entry in its bucket).

## 6. Registration

`GLMeta.java:74` already registers `LEVEL_EFFECT`/`CHUNK_EFFECT`. Packet `AreaEffectSyncPacket` via `GensokyoLegacy.HANDLER` (`init/GLPackets.java`). Events live in `event/GLMetaEventHandlers.java` (GAME bus) and `event/GLClientEventHandlers.java` (CLIENT `LoggingOut`/`Level.Unload`/render stage).

