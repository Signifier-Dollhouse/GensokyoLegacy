# Nitori Backpack (`nitori_backpack`) — UUID-backed shared storage, one menu per page

Status: implemented (v1 + doll/ammo supply + kappa variant + kappa magnet + iron dragonfly +
mechanical arm + shared upgrades including gadgets + doll upgrade and overlay layout). §11 lists the
in-game verification pass.

`nitori_backpack` is a Nitori-made backpack that keeps its contents **in world saved data, not in the
item stack**. The item only carries a UUID (`gensokyolegacy:backpack_id`), and the storage behind that
UUID is a `BackpackStorage` saved data of its own, at `world/data/nitori_backpack/<uuid>.dat`. The
item and a placed backpack block are therefore two handles on the same storage object rather than two
copies of an inventory. Shared upgrades, including gadgets, are part of that storage too (§2.2), so
copied handles share contents, upgrades and gadgets alike.

Worn in the chest slot or a Curios slot, the item is also a supply source for dolls and
projectile weapons (§3.5). A backpack merely carried in the inventory is storage only.

The screen has two pages — open storage (default) and secured storage — one menu each, switched
from the right sidebar's storage button rather than an l2tabs tab strip.

The Kappa backpack (`kappa_backpack`, §13) is the same saved-data storage with only the open section
and shared upgrades: no secured page, its sidebar storage button stays locked, and it is sold by
Nitori rather than crafted.

The placed block uses the Blockbench model and 64×64 texture already in `temp/`; the item icon is the
provided 16×16 `temp/` art.

## 1. Why saved data

| | item component (L2Backpack 1.21) | saved data (this feature) |
|---|---|---|
| item plus placed block | must copy contents in and out | both handles read one object |
| size | 153 slots of NBT on the stack, synced with the item | six bytes of UUID on the stack |
| two simultaneous changes | copy-on-write loses one | single-slot writes cannot clobber each other |
| losing the item | contents lost with it | contents survive; the entry is orphaned |

The last row is a deliberate trade: a deletion is not detected, so every storage file ever created is
kept (§2.4). A future prune can scan the data folder and use the stored `lastAccess` stamp; v1 does
not delete.

L2Backpack is the reference for the *menu*, *provider* and *opening* mechanics. Its item-backed
`BagItemHandler` copies the whole list, mutates, then writes it back, so two handlers on the same bag
can lose writes; that pattern is not reused. Its pickup/remote/upgrade/tool features are out of scope.

## 2. Data model

### 2.1 Sections

`BackpackSection` is the single source of truth for sizes and rules:

| section | size | page | item handler | accepts |
|---|---|---|---|---|
| `OPEN` | 54 | open | indices 0–53 | any valid content (§3.1); tank columns and doll-overlay cells disabled; locked slots target-only |
| `SECURED` | 54 | secured | no | any valid content |
| `UPGRADE` | 6 | open, secured (read-only) | no | `#gensokyolegacy:backpack_upgrade` (shared storage, §2.2) |
| `DOLL` | 8 | open (overlay) | no | `DollItem`, only while `doll_upgrade` is installed |

Only `OPEN` is exposed to automation. Locked open slots accept only their target and are
insertion-only to automation (§3.3, §4).

Upgrade slots accept `#gensokyolegacy:backpack_upgrade` (`stacking_upgrade`, `fluid_tank`,
`fluid_stacking_upgrade`, `doll_upgrade`, `kappa_magnet`, `iron_dragonfly`, `air_tank`,
`mechanical_arm`) and are shared through `BackpackStorage.upgrades` (§2.2–2.3). Gadgets are ordinary
one-per-slot upgrades; an upgrade that needs a reserved slot uses the adjacent open slot in the same
row, column 0 (§16–17).
Doll slots are the worn doll source and destination for the glove, and open storage is the doll's
ammo and the player's projectile reserve (§3.5); neither is part of the doll *loadout*, which stays in
`DollData`. Doll storage is unavailable unless a `doll_upgrade` is installed. The open grid
is 9 columns by 6 rows: installed fluid tanks disable the rightmost columns (at most four), and the
`doll_upgrade` overlay disables the bottom-left 4×2 cells. Section sizes are fixed by
`BackpackSection`; an upgrade item never resizes storage.

### 2.2 Shared upgrades and gadgets live in storage

There is no gadget item component and no separate gadget page. All six upgrade slots live in
`BackpackStorage.upgrades`, accepted by `#gensokyolegacy:backpack_upgrade`, and every handle of the
UUID — item, copy, placed block — sees the same upgrades and gadgets. The open page's left column
edits them through the `BackpackUpgrades` facade; the secured page shows the same column read-only.
Tank fluid and lock state live in the same storage.

- Gadgets (`kappa_magnet`, `iron_dragonfly`, `air_tank`, `mechanical_arm`) occupy upgrade slots like
  any other upgrade; each slot holds one item and `BackpackUpgrades.canSet` rejects stacks of more
  than one.
- Upgrade items that provide a reserved slot, currently the iron dragonfly and mechanical arm,
  designate the adjacent open slot directly instead of keeping reserved-slot storage: upgrade index
  `i` maps to open row `i`, column 0 (`i * 9`). When the doll overlay disables that open cell (rows
  4–5 for upgrade slots 4–5), the upgrade loses access as if the slot were empty. There is no
  reserved row in the GUI.
- The placed block keeps only its UUID, display name, flight power and air charge as `@SerialField`s;
  shared upgrades stay in saved data, so placing or breaking never copies gadget rows (§7).
- Section facades reject `BackpackSection.UPGRADE`; shared upgrades are reached only through
  `BackpackUpgrades` over `BackpackStorage.rawUpgrade`.
- Menu slots are direct item handlers (`ItemHandlerCopySlot` over `BackpackSectionHandler`,
  `BackpackSharedUpgradeHandler` and `BackpackLockHandler`); the shared row edits storage through
  `BackpackUpgrades`. Reads return copies, so shared lists are never mutated in place.
- Per-handle flight power, the flight enable marker and air charge remain item components on the
  handle, not saved data; the placed block carries them across placement and breaking (§7, §16).

### 2.3 `BackpackStorage`

`content/attachment/backpack/BackpackStorage.java` is itself the saved data — one file per backpack
(§2.4) — `@SerialClass`, three content `ArrayList<ItemStack>` fields, six shared upgrade slots, four
tanks with lock targets, 54 open-slot lock targets and the owner (`TANK_SLOTS = 4`):

```java
@SerialField ArrayList<ItemStack> open = filled(54);
@SerialField ArrayList<ItemStack> secured = filled(54);
@SerialField ArrayList<ItemStack> doll = filled(8);
@SerialField ArrayList<ItemStack> locks = filled(54);   // lock target, EMPTY = unlocked
@SerialField ArrayList<ItemStack> upgrades = filled(6); // shared upgrades
@SerialField ArrayList<FluidStack> tanks = filledFluids(4);
@SerialField ArrayList<FluidStack> tankLocks = filledFluids(4);
@SerialField UUID owner = Util.NIL_UUID;
@SerialField String ownerName = "";
@SerialField long lastAccess;
```

- `@OnInject` normalises every list to its section size and replaces nulls with `ItemStack.EMPTY`,
  so a partially written or older entry loads safely; tanks past the installed tank count are
  cleared. A legacy 27-entry lock list (from the removed consumable section) is discarded rather
  than reinterpreted as open locks; the old consumable contents are also dropped.
- Access is through the section facades; `BackpackStorage.rawGet` / `rawSet` are package-private,
  copy-on-write, one-slot writes called only by those facades. There is no list-copy API and no
  `writeAll`, which is what keeps concurrent handlers honest (§8). `list(UPGRADE)` in the storage
  helper throws because shared upgrades are not a `BackpackSectionStorage`; `BackpackUpgrades` uses
  the package-private `rawUpgrade`/`rawUpgradeSet` accessors instead.
- Shared upgrades live in `upgrades` (`BackpackSection.UPGRADE` = six slots). `BackpackUpgrades`
  validates every transition: only upgrade-tag items fit; tank and mechanical arm counts are capped
  at four; removing the last `doll_upgrade` moves stored dolls into open storage; removing a tank
  requires the dropped rightmost tanks to be empty; removing the last stacking upgrade requires no
  oversized stack; adding a tank or installing `doll_upgrade` relocates items out of newly disabled
  open slots.
- Fluid tank state lives in `tanks` and `tankLocks` (four slots each). Tank arrays are addressed by
  tank index; `BackpackUpgrades` trims fluid and lock state for dropped rightmost tanks and
  relocates open items when columns become unavailable.
- `BackpackOpenStorage.lock(i)` copies the current stack as the target with count 1 and refuses an
  empty slot; `unlock(i)` clears it; `clearSlot(i)` empties the slot without touching the lock.
  `isLocked(i)` is `!lock.isEmpty()`. Tanks lock through `BackpackFluids.toggleLock`/`clearTank`.
- `lastAccess` (game time) is refreshed on resolve, at most once per in-game day (24000 ticks), so a
  later prune can read recency without a format change. A storage never resolved is never touched.

**Owner** is the player that created the storage: the first player to open the backpack (crafting
cannot know the crafter, and the UUID is stamped on first access, not in the recipe). It is written
once; trading or placing does not transfer it. Nothing is gated by it: any player may open, fill,
take from or re-lock any backpack, so the field is informational only, for a future "owned by"
tooltip.

- A hopper can reach a fresh backpack before any player does, so the owner stays `NIL_UUID`; the first
  player open fills it in. `ownerName` follows the same first-write rule and is display-only.
- `owner`/`ownerName` are never cleared, so an orphaned storage remembers who it belonged to when the
  prune is written.

### 2.4 One file per backpack

Vanilla mechanics that decide this (`SavedData`, `DimensionDataStorage`, `IOUtilities`):

- One `SavedData` instance *is* one gzip NBT file: `getDataFile(name)` is
  `new File(dataFolder, name + ".dat")`, so a name with a slash creates a subdirectory.
- `computeIfAbsent` caches the resolved instance under its name for the life of the server; nothing
  evicts. A name with no file resolves to a fresh instance from the factory.
- `DimensionDataStorage.save()` walks that cache each autosave and calls `save(file)` on each entry,
  which serialises and writes **only if `isDirty()`**. Serialisation runs on the server thread;
  NeoForge moves the file write to the IO worker.
- `isDirty()` is exact by default (`false` until `setDirty()`). l2core's `BaseSavedData` hardcodes
  `true`, which would rewrite every touched file at every autosave, so it is not used here.
- `SavedData.save` hands the write to `IOUtilities.atomicWrite`, which creates its temp file in
  `targetPath.getParent()`: **the directory must already exist**, or the write fails.
- That failure is swallowed — `save` logs it and still calls `setDirty(false)` — so a missing
  directory loses the change silently. Ensuring the directory exists is mandatory, not defensive.
- Neo's stale-temp cleanup scans `world/data` at depth 1 with the file name as prefix, so temps left
  in `nitori_backpack/` are never cleaned. They are cosmetic; `atomicWrite` deletes its own temp on
  failure.
- There is no removal API for a cached name. Pruning means `set(name, null)` plus deleting the file;
  `save()` null-checks, so a null entry is skipped.

| | one map | one `SavedData` per backpack (chosen) |
|---|---|---|
| files | one | one per backpack ever used, orphans included |
| first access | whole file read + every backpack deserialised | one small file |
| autosave | whole map serialised when anything changed | only touched backpacks |
| memory | all backpacks | all backpacks (cache never evicts) |
| orphan prune | remove a map entry | delete file + `set(name, null)` |
| corruption | every backpack in one file | one backpack |

**Verdict: one file per backpack.** First access reads one small file instead of every backpack,
autosave writes only what changed, corruption stays local, and the dirty flag is vanilla's exact one —
no override. The price is one file per backpack ever used and a cache that keeps them all resident,
which a single map would also do; `lastAccess` makes a later folder scan viable, and v1 does not prune.

Invariants this design forces:

- `BackpackStorage extends SavedData` directly and never overrides `isDirty()`. Every mutation calls
  `setDirty()` on itself; vanilla clears the flag after handing the write to the IO worker.
- Every access resolves through `server.overworld().getDataStorage()`, so a backpack carried in the
  Nether and the same item in the Overworld reach one name.
- `world/data/nitori_backpack/` is created before the first save from
  `server.getWorldPath(LevelResource.ROOT).resolve("data/nitori_backpack")`. `resolve` creates it
  before any `setDirty()` can happen, so a save always finds it.
- A missing file is a fresh storage, not an error: `readSavedData` only reads when the file exists.
- A new storage starts clean and writes no file until something changes; an untouched backpack has
  no file at all.

### 2.5 Resolving and naming

`content/attachment/backpack/BackpackStorage.java` holds the static resolution helpers; there is no
aggregate saved data:

- `name(id)` is `"nitori_backpack/" + id`, which `getDataFile` turns into
  `world/data/nitori_backpack/<uuid>.dat`.
- `FACTORY = new SavedData.Factory<>(BackpackStorage::new, BackpackStorage::new)`, the two-arg form
  (no `DataFixTypes`; add one only if the format ever needs a datafix). The second constructor runs
  `new TagCodec(provider).fromTag(tag, BackpackStorage.class, this)`, as `PendingItemStorage` does, so
  inline field defaults survive a tag that lacks a field.
- `resolve(MinecraftServer server, UUID id)` ensures the folder, then
  `server.overworld().getDataStorage().computeIfAbsent(FACTORY, name(id))`.
- Folder creation is memoised against the server instance, because `stillValid` resolves every tick
  (§5.7); a new integrated-server instance resets the flag and re-creates the folder.
- Callers hold a server: player paths use `player.server`; the item handler's capability context has
  no level and uses `ServerLifecycleHooks.getCurrentServer()`, returning `null` on the client.
- `delete(MinecraftServer, UUID)` is written for the future prune but unused in v1: `set(name, null)`
  then `Files.deleteIfExists`. The next `resolve` of a pruned but still-held UUID creates an empty
  storage, which is why a prune must only target orphans.

### 2.6 UUID and owner

`GLBackpacks.DC_BACKPACK_ID` (`DCReg.uuid`) is the only data the item carries:

- `ensureUuid(ItemStack)` returns the existing UUID or assigns `UUID.randomUUID()` and writes it.
  **Server side only** — tooltips and client code never assign.
- A UUID is never regenerated. Copying the component (creative middle-click, placing and breaking)
  is exactly what makes two items aliases on purpose.
- `AbstractBackpackItem` calls it before opening or placing. The item capability never assigns one: a
  stack without a UUID has no item handler, so a pipe cannot create storage behind the player's back.
- A backpack with no UUID is indistinguishable in the GUI; the first server-side access creates the
  empty storage.
- The item tooltip appends the first 8 hex digits of the UUID in dark grey (`ChatFormatting.DARK_GRAY`)
  when a UUID is present, so copies sharing one storage show the same tag; a stack without a UUID
  shows no line, because tooltips never assign one.

## 3. Item handler

`BackpackItemHandler implements IItemHandlerModifiable` (`content/item/backpack/`), created per
query, resolving the storage by UUID on every call.

| index | slot |
|---|---|
| 0–53 | `OPEN` 0–53 |

The handler is a thin composite over `OpenSectionHandler`, whose rules live in
`BackpackOpenStorage`; Kappa composes only the same open handler.

### 3.1 Validity

- `isValidContent(stack)`: not a backpack item and
  `stack.getItem().canFitInsideContainerItems()`. This also keeps shulker boxes and other mods'
  container items out.

### 3.2 Insertion

`insertItem(i, stack, simulate)` is per-slot. An enabled open slot takes valid content; a locked
open slot accepts only `ItemStack.isSameItemSameComponents(lockTarget(i), stack)`, including when the
slot is empty. This is the only way automation creates a new stack in a locked open slot. Empty
unlocked open slots accept normally.

`BackpackOpenStorage.enabled(slot, tankCount, dollUpgrade)` is the shared check: columns
`0 .. 8 - tankCount - 1` are enabled, minus columns 0–3 of rows 4–5 while `doll_upgrade` is
installed. Tank columns and doll-overlay cells refuse operations, and
`OpenSectionHandler.getSlotLimit` returns 0 there. Manual placement on the open page also checks the
lock target through the hidden mirror slots (§4.3), and shift-click respects the same `mayPlace`.
`simulate = true` never mutates a list.

### 3.3 Extraction

Automation extraction serves open storage (indices 0–53). A **locked** slot returns `EMPTY` and
never mutates, so locks are insertion-only to hoppers and pipes. Disabled slots also return `EMPTY`.
Manual takes from a locked slot are unaffected: they go through `BackpackSectionHandler.remove`, not
`extract` (§4).

The doll supply and projectile search read `BackpackOpenStorage` directly on the server instead of
going through a capability.

### 3.4 Limits and client

- `getSlotLimit` is 64; `insertItem` clamps with the incoming stack's own max size.
- Section sizes are fixed; fluids disable open columns dynamically and `doll_upgrade` disables/overlays
  the bottom-left 4×2 open cells, but no upgrade changes the slot count of a section.
- The capability is registered for both the item and the block entity. The item provider returns
  `null` when `ServerLifecycleHooks.getCurrentServer()` is null (client) or the stack has no UUID,
  because storage lives on the server and only a player action assigns it. Menus do not need a live
  client handler: client slots are backed by an empty `ItemStackHandler` of the same size, filled
  by vanilla menu sync, and apply the same membership predicates, stacking limits and shared-upgrade
  transition mirror as the server from synced data-slot flags (stacking active, doll occupancy,
  oversized content).

### 3.5 Player supply: dolls and ammo

The player's own actions reach a **worn** backpack directly on the server (`BackpackAccess`), never
on the client. Only the chest slot and any Curios slot count; a backpack in the inventory is
storage only and is never a supply source. Two handles on one UUID are searched once.

- **Glove summon** draws `DollItem`s from a worn backpack's `DOLL` section (only while a
  `doll_upgrade` is installed) before the player inventory. **Recall** (itemize, the stray sweep,
  deferred `tryItemize`) fills a free `DOLL` slot before the inventory, and the free-slot gate counts
  a free doll slot, so a full inventory no longer refuses a recall.
- **Doll supplies** (`DollSupplies`) spend a held hexbrew from open storage before the loadout when
  a doll throws, and replace a folded talisman that spent its last use with a folded
  `TalismanPaperItem` of the same kind from open storage, for both the heal hand and the core.
  A doll owned by a character has no player owner and keeps the loadout fallback.
- **Projectile search** (`LivingGetProjectileEvent`) offers the first matching open-storage stack
  only when the inventory found no ammo. The slot stack is returned **uncopied**, so vanilla's
  `draw`/`useAmmo` split shrinks it in place: an early bow release (no draw) consumes nothing, and
  no second consumption path is needed. The slot is dirtied before it is handed over so the shrink
  saves. Only the server answers; the client learns the use from the synced using-item flag and
  still plays the draw, so no storage reaches the client.
- Locks are insertion rules, so a reserved open slot is drained like any other by supply lookups.

## 4. Open slot and tank locking, delete mode

Locking reserves an open-storage slot for the item that was in it when locked, or a fluid tank for
its current fluid. It is the contract that lets automation refill a known slot and keeps the
player's supplies where they were put. Delete mode is the matching destructive tool for clearing
items or fluid without leaving the page.

### 4.1 Open slots

- A slot can only be locked while it holds an item. `BackpackOpenStorage.lock(i)` copies the stack
  (count 1, full components) as the target; the slot keeps its contents.
- While locked, **insertion** accepts only the target: manual placement, shift-click, item-handler
  insertion and magnet alike. A non-matching item is refused, so a locked slot cannot be replaced by
  another item. An empty locked slot still accepts the target, which is the refill path.
- The **player** takes from a locked slot exactly as from an unlocked one through the menu adapter.
  Automation cannot extract from a locked slot (`BackpackOpenStorage.extract` returns `EMPTY`), so
  locks are insertion-only to hoppers and pipes.
- Emptying the slot, by hand or through delete mode, does not unlock it, and the target is not
  consumed by the player.
- `unlock(i)` clears the target; contents are untouched. Changing the target means unlock and lock
  again. `clearSlot(i)` empties the slot without touching the lock.
- The target is compared with `ItemStack.isSameItemSameComponents`.

### 4.2 Modes and buttons

Lock and delete are exclusive client-side modes on `BackpackScreen` (`ToggleMode.NONE/LOCK/DELETE`),
so a normal click never changes a lock or deletes an item by accident:

- Lock and delete modes live on the 16×16 right-sidebar buttons at column 198: row 4 lock
  (`bp_lock_*`) and row 5 delete (`bp_delete_*`), starting at y=19 with an 18px pitch. States are
  normal (`_1`), hovered (`_2`) and active (`_3`); unavailable rows draw `bp_locked`. A click
  toggles its mode; enabling one disables the other, and clicking the active button returns to
  normal play. Left and right click both toggle.
- While a mode is active its 16×16 cursor icon (`bp_lock_icon` or `bp_delete_icon` from the supplied
  transparent art) is drawn centered on the cursor, above tooltips, so the active click action is
  always visible.
- In **lock** mode, clicking an open slot sends a lock toggle (locked → unlocked, unlocked and
  holding an item → locked, unlocked and empty → nothing); clicking a tank toggles that tank's lock.
  A locked empty slot therefore reads as "click to remove the lock".
- In **delete** mode, clicking an open slot clears it, clicking a tank empties its fluid, and on
  the secured page clicking a secured slot clears it.
- Clicks on the tank swap arrows are handled before the tank mode interception, so swapping still
  works in every mode. The rest of the page also remains usable; only the open slots and tanks are
  intercepted.
- With no mode active, clicking a tank uses the container fill/drain interaction (§5.3) and clicking
  an open slot moves items normally.
- Hovering an open slot in lock mode reads "click to lock" / "click to unlock"; hovering any locked
  slot shows the target in a `LOCKED` tooltip line. Delete mode adds no extra tooltip.
- `mode` is a screen field, not a menu field, and is off whenever a menu opens, including after a
  page switch. The server does not track it: button ids carry the action and are validated on the
  server. The lock row is available only on the open page; the secured page draws it as locked. The
  delete row is available on both pages.

### 4.3 Menu buttons and lock mirrors

`BackpackMenu.clickMenuButton(player, id)` uses the vanilla button packet:

- Storage slot actions: `OPEN_CONFIG + index * 2 + action` for index 0–53 (`200`–`307`), action `0`
  lock toggle (open page only), `1` delete (both pages; the secured page indexes its own 54 slots).
  The server checks that an open slot is enabled and a secured index is in range.
- Tank actions: `TANK_CONFIG + index * 2 + action` for index 0–3 (`310`–`317`), action `0` swap left,
  `1` swap right. Tank mode actions: `TANK_MODE + index * 2 + action` (`320`–`327`), action `0` lock
  toggle, `1` clear. Tank clicks with no mode use `TANK_CLICK + index` (`400`–`403`).
- Page switches use ids `100 + page.ordinal()` (§5.5), so the id spaces never collide.
- On the client `clickMenuButton` only reports that the id belongs to the current page;
  `BaseContainerScreen.click(int)` sends the packet. No custom packet and no menu data slot.

The client needs the target to draw the veiled ghost, the red lock frame and client-side lock checks.
The open page appends 54 **inactive mirror slots** after the real open/doll slots
(`OPEN_MIRROR_START = OPEN_END`, indices 104–157):

- server side the mirror reads `BackpackOpenStorage.lockTarget(i)` through `BackpackLockHandler`;
  client side it is an `ItemStackHandler` slot filled by menu sync.
- `isActive()` is false, so vanilla neither draws nor hit-tests them; `mayPickup`/`mayPlace` are false
  too, and quick-move and content endpoints ignore them.
- They are still normal menu slots, so the existing slot sync delivers the targets on open and on
  every change. `locked == target non-empty`, so no separate flag is needed.
- Tank lock ids arrive as one data slot per tank alongside the fluid id/amount;
  `BackpackMenu.isTankLocked` and `getClientTankLock` read them on the client.

### 4.4 Rendering

`BackpackScreen` overrides `renderSlot` for the 54 open slots and draws before `super.renderSlot`,
so the real contents stay on top. The frame uses the slot's 18×18 rect at `(x - 1, y - 1)`, the veil
the 16×16 item area:

0. active open slot appointed by an installed upgrade (`BackpackUpgrades.appointedSlot`, currently
   the iron dragonfly's row/column-0 fuel cell): blit the supplied 18×18 `bp_fuel` slot art at
   `(x - 1, y - 1)`, underneath the lock ghost/frame and the item. Disabled tank columns and
   doll-overlay cells are inactive and get no fuel slot;
1. locked and empty: draw the mirror stack (`renderFakeItem`, no count) as the target ghost;
2. locked and empty: fill the item area with the slot background colour at alpha 0x80
   (`0x804B5C8E`, RGB (75,92,142)) through `RenderType.guiOverlay`, so the ghost reads as
   transparent and reserved rather than as a real stack. A plain `fill` uses `RenderType.gui`, which
   depth-tests; a GUI item renders at a nearer z index, so the veil is rejected behind the ghost. The
   overlay type has no depth test (it is what vanilla uses for the slot highlight, and what
   `HandswapScreen` in L2Backpack uses for this same veil);
3. locked: blit the `bp_lock_frame` side sprite over the 18×18 rect, whether the slot holds an item or
   not. The frame is supplied art (`sprites/bp_lock_frame.png`, a dotted red 18×18 frame of 2px
   dashes and 2px gaps), not four `fill` lines, so its corners and colours stay in the texture;
4. `super.renderSlot` draws the actual item, or nothing.

Unlocked slots get no extra pass. A locked filled slot shows its real item in a dotted red frame,
and a locked empty slot shows the veiled target. A locked fluid tank draws the 16×16 `bp_lock_icon` side
sprite over the top of its column frame and adds a `LOCKED` line to its tooltip.

### 4.5 Tank locking and delete

Tanks use the same lock/delete modes from the right sidebar, with clicks only on the tank area:

- Locking a non-empty tank stores its fluid as the target; the lock survives emptying, and swapping
  moves fluid and lock together. `BackpackFluids.canFill` refuses another fluid while locked, so the
  tank only accepts its target fluid again.
- Delete mode empties the tank through `BackpackFluids.clearTank` and leaves the lock in place.
- The tank config panel no longer has lock/delete buttons: it keeps only the two 7×8 swap arrow
  buttons (`bp_fluid_left_*` / `bp_fluid_right_*`), whose tooltips are `FLUID_MOVE_LEFT` /
  `FLUID_MOVE_RIGHT`.

## 5. One menu per page

`BackpackMenu extends BaseContainerMenu` and `BackpackScreen extends BaseContainerScreen`
are registered once as `GLMisc.NITORI_BACKPACK`, and both take a `BackpackKind` and a
`BackpackPage`. The Kappa variant reuses the same menu and open page with `BackpackKind.KAPPA`,
and its sidebar storage button is locked (§13).

### 5.1 Why a menu per page

Each page is its own menu and its own `MenuLayoutConfig`. That is more files than one 243-slot menu,
but each piece stays small and uniform:

- a page only adds the slots it shows, so `quickMoveStack`, slot predicates and the layout are
  page-local instead of one large switch over every section;
- each page gets its own texture and slot grid, so a page never draws slots it does not have;
- no client-only page field and no slot parked off-panel: hidden comps (open tank/doll overlays) are
  placed by the layout and gated by `isActive()`.

The cost is that switching a page from the sidebar reopens the menu: the carried stack and the
cursor position are saved and restored around the reopen (§5.5), the screen is rebuilt with the new
page, and nothing else observes the switch. Storage lives outside the menu, so a hopper mid-insert
is unaffected.

### 5.2 Slot order

Player inventory is bound first by `BaseContainerMenu` (indices 0–35) in every page, then:

| page | indices | content |
|---|---|---|
| open | 36–41 / 42–95 / 96–103 / 104–157 | `UPGRADE` 0–5 / `OPEN` 0–53 / `DOLL` 0–7 overlay / open lock mirrors 0–53 |
| secured | 36–41 / 42–95 | `UPGRADE` 0–5 read-only / `SECURED` 0–53 |

The item handler's 0–53 is independent of these indices; only its mapping array relates them.
`BackpackMenu` overrides `bindPlayerInventory` to shift the 176-wide player inventory 22px right
(`x=30`), centering it in the 219-wide panel.

Server slots are `ItemHandlerCopySlot`s over thin `IItemHandlerModifiable` adapters:
`BackpackSectionHandler` over a section facade, `BackpackSharedUpgradeHandler` over
`BackpackUpgrades` and `BackpackLockHandler` over the read-only lock mirror. Client slots use an empty
`ItemStackHandler` of the same size, filled by vanilla menu sync. Menu writes go straight through the
adapters to the facades, skipping no-op writes with `ItemStack.matches` so ordinary clicks do not
dirty storage. `ItemHandlerCopySlot` caches the stack it returns and writes it
back through `setStackInSlot` when vanilla calls `setChanged`; its `mayPickup` probes
`extractItem(..., simulate)`, while `remove` splits and writes back the remainder. Because every
slot read queries the facade afresh, vanilla's next `broadcastChanges` sees a hopper or a second
viewer changing storage without a custom update path.

`BackpackSlot extends ItemHandlerCopySlot` and adds the per-section `mayPlace` (§3/§4) and stacking
limits. Open slots additionally check the synced lock target and disable tank columns (rightmost
columns) and doll-overlay cells (bottom-left 4×2 while `doll_upgrade` is installed).
`SharedUpgradeSlot` adds the partial-removal cap; on the secured page it is read-only (refuses
placement, pickup and removal) while still rendering the shared items. `LockSlot` keeps the mirror
inactive, and the doll overlay slots are active only while `doll_upgrade` is present. Both pages'
left columns bind the `UPGRADE` section over one shared storage list.

### 5.3 Layouts

One generated layout per kind, both pages sharing it, 219 wide and 223 tall, in base-panel mode: the
219×223 `nitori_backpack_panel` art is drawn directly and side sprites are packed starting at x=219.
The Nitori `nitori_backpack` texture keeps the blue palette; the Kappa `kappa_backpack` texture
recolors the same panel and side sprites with the Kappa block texture's green palette.
Player inventory slots sit at `getPlInvX() + 22 = 30` (the `BackpackMenu` override) and
`getPlInvY() - 1 = 140` (the panel's bottom border adds one row below the grid):

| layout | content |
|---|---|
| `nitori_backpack` | `upgrade` 1×6 at (4, 19); `open` 9×6 at (29, 19); hidden `doll` 4×2 at (29, 91); hidden `fluid` 9×5 at (29, 19) and `fluid_config` 9×1 at (29, 109) for tanks |

- Both pages use the same layout, texture and `open` grid comp; the secured page reuses the same
  nine-by-six slot rect. The texture/layout id is selected by `BackpackKind`; every page is 223 tall,
  so the panel and the player inventory keep their screen position when the page changes.
- Player inventory slots end at x=191, hotbar 58 below at y=198; the 30px left margin balances the
  27px right margin before the 176-wide inventory. `renderLabels` draws the inventory label at
  (30, 132) and centers the page title at y=4, replacing the base labels.
- The open page's 54 lock mirrors are placed outside the panel (the generator accepts any
  coordinate) because they are never drawn. The left sidebar's six real upgrade slots use the
  upgrade column art baked into the panel background; the open and secured grids are drawn from the
  supplied regular `bp_slot` 18×18 slot art. The right sidebar's function/storage/lock/delete
  buttons and the two locked empty cells are drawn and hit-tested by the screen over side sprites at
  x=199, y=19+18·row.
- The open page's tank fluid rendering uses the `fluid` comp over rows 0–4 of the open grid and the
  `fluid_config` comp at row 5; both are overlays, not real slots. The supplied `bp_tank` side sprite
  is the full 18×108 fluid column (five fluid rows plus the one-row config panel) and is blitted
  once per tank; fluid tiles bottom-up 16px wide inside its inner window (x+1, width 16; full sprite
  U range; rows y+2..y+88) without scaling. The two 7×8 arrow buttons (`bp_fluid_left_*`,
  `bp_fluid_right_*`) sit over the config panel's button boxes at cell frame x+1 and x+10,
  y=frameTop+2; only the normal state 1 is drawn (state 2 is the pressed art, not a hover state).
- The doll overlay template uses y=99, generating y=91 and aligning with open rows 4–5; the screen
  draws the supplied 18×18 `bp_doll` slot art only while `doll_upgrade` is installed.
- Coordinates are tuned in game; the generator derives the layout JSON from the template, so they are
  never hand-written.

### 5.4 Sidebar controls and no tab strip

The backpack screen no longer uses l2tabs; there is no tab strip, no backpack tab tokens, no l2tabs
data-map entries for it, and no JEI `SideTabProperties` hook. `GLMisc` still registers only the quest
tab through `TAB_REG`.

- The right sidebar is a column of 16×16 buttons at x=199, starting at y=19 with an 18px pitch:
  row 0 function (`bp_function_*`), row 1 storage (`bp_storage_*`), rows 2–3 permanently locked
  cells drawn with the supplied `bp_locked` (`未解锁区`) sprite, row 4 lock mode (`bp_lock_*`) and
  row 5 delete mode (`bp_delete_*`).
- Button states are `_1` normal, `_2` hovered and `_3` active/selected. The function button is
  selected while the open page is open, the storage button is selected while the secured page is
  open; lock/delete are selected while their mode is active.
- On the open page, row 0 is an available placeholder with no tooltip and no action, and row 1
  switches to `SECURED` when the kind allows it (the storage row is locked on Kappa because
  `SECURED` is not allowed). On the secured page, row 0 switches back to `OPEN` with the
  `PAGE_OPEN` tooltip, row 1 is selected and a no-op, row 4 is locked, and rows 2–3 ignore clicks on
  every page and show no tooltip.
- Lock/delete buttons toggle the modes (§4.2): lock only on the open page, delete on both pages.
  The function row switches to `OPEN` from the secured page, the storage row switches to `SECURED`
  from the open page, and both use `switchPage` (§5.5).
- The title is drawn centered on every page (`openLabel()` on open, `page.title()` on secured),
  and the Kappa title replaces the open title for `KAPPA`.
- `BackpackScreen` does not override `init()`; JEI uses the default panel rect, which needs no
  tab-strip widening.

### 5.5 Switching pages

The sidebar storage button turns a click into a menu button id, not a client-side field write:

- Function/storage row click → `BackpackScreen.switchPage(page)` → `click(100 + page.ordinal())`.
- `clickMenuButton` on the server rejects the current page, pages not `allowed(kind)` and ids outside
  the page range; otherwise it reopens the menu:
  `ItemStack carried = getCarried(); setCarried(ItemStack.EMPTY); PACKET_HANDLER.toClientPlayer(new CacheMouseToClient(), player); player.openMenu(provider.withPage(page), buf -> buf.writeByte(page.ordinal())); player.containerMenu.setCarried(carried);`
  That is exactly `CuriosEventHandler.openMenuWrapped`'s idiom, needed because a plain reopen hands the
  carried stack to the inventory menu and the new menu starts with an empty one.
- `CacheMouseToClient` is sent just before `openMenu`, the order `SimpleMenuAction` uses, so
  `MouseCache.onReleaseMouse` re-grabs the cursor where the sidebar button was clicked when the new
  screen is installed instead of leaving the reopened menu with a stale pointer.
- `player.openMenu(provider, writer)` makes NeoForge send the extra byte in `AdvancedOpenScreenPayload`,
  so `fromNetwork` can read the page; a `null` buffer (a path that opens without extra data) means
  `OPEN`.
- On the client `clickMenuButton` only returns true for ids 100–101 (the packet does the work), the
  same split as the lock/delete and tank buttons.
- Reopening re-runs the provider, so the item path re-resolves the `PlayerSlot`; if the backpack has
  been moved meanwhile the new menu fails `stillValid` immediately and closes (§5.7).

### 5.6 Shift-click

Routing is by validity inside the current page, so it differs per page:

| page | player → | content → |
|---|---|---|
| open | doll (if doll overlay enabled) → doll overlay; upgrade → upgrade column; valid content → open slots | player inventory |
| secured | the page's 54 slots (read-only upgrade column skipped) | player inventory |

Within a page, stack-merge first, then the first empty slot. Mirror slots are never quick-moved and
`contentEnd()` stops before them. `BaseContainerMenu.quickMoveStack`'s two-range assumption is
overridden, since even a single page mixes multiple predicates (doll, upgrade, valid content). Open slots apply their lock target through `mayPlace`, so shift-click cannot place a
non-matching item in a locked slot either. Shared upgrade stack removal is capped by
`BackpackUpgrades.maxRemovable` so partial tank/stacking stacks cannot bypass the validity gates.

### 5.7 Validity

`stillValid` is checked on the server every tick (the base menu has a `broadcastChanges` guard):

- item path: the source `PlayerSlot` still holds an item whose UUID equals the menu's UUID. Moving,
  dropping or replacing the backpack closes the menu. The item does not need to stay in its slot, and
  the slot is not force-locked; closing is enough because the storage outlives the menu.
- block path: the block entity is still at the position, holds the same UUID, and the player is
  within 8 blocks (vanilla chest rule).
- client menu: always valid; it holds no authoritative storage.

## 6. How it opens

| interaction | path |
|---|---|
| right-click in air | `Item.use` → resolve the hotbar/offhand slot → provider |
| right-click a block, not sneaking | `BlockItem.useOn` override → provider |
| right-click a backpack in the player inventory | `InvClickItem` through the existing `GLClickHandler` (`WritableStackClickHandler`) → `CacheMouseToClient` + provider |
| right-click a placed backpack | block `useItemOn`/`useWithoutItem` → block entity provider |
| sneak-right-click a block | `super.useOn` places the backpack block |

Openers follow `TalismanPocket`: `BackpackMenuProvider` implements `MenuProvider`, `createMenu` builds
the page's menu from the `PlayerSlot` or the block entity. The provider carries the page and is
reconstructed with `withPage` for a page switch. The click handler already covers any `InvClickItem`, so
no new handler or tag is needed (the backpack is `stacksTo(1)`, so the quick-access tag check never
applies). A backpack inside a chest cannot be right-click-opened: l2menustacker only registers a
source for the player inventory and the ender chest; move it to the player inventory first.

## 7. Placed backpack

`content/block/functional/backpack/` — `BackpackBlock` (`DelegateBlock` with `BlockTemplates.HORIZONTAL`,
custom shape, use methods) and `BackpackBlockEntity extends BaseBlockEntity`.

- The block is the item's own block: `NitoriBackpackItem extends BlockItem`, so placement and breaking
  are vanilla paths. `stacksTo(1)`.
- Placement copies the UUID, custom name, flight power, flight enable marker and air charge into the
  block entity; `ensureUuid` runs before `super.useOn`. The block entity stores **only** those:
  contents, shared upgrades, gadgets and tanks stay in shared saved data.
- `Capabilities.ItemHandler.BLOCK` returns the same handler as the item path, over the block entity's
  UUID. Hoppers can insert into and extract from open storage, exactly as with the item; locked open
  slots accept only their target and are not extracted from.
- Right-click (any hand, not sneaking) opens the open-storage page; the block entity is the
  `MenuProvider`. Sneaking lets a held item place normally.
- Breaking drops a backpack stack with the same UUID, name, flight power, flight enable marker and air
  charge (`getDrops` and `getCloneItemStack` read the block entity); the shared storage is unaffected.
  A missing block entity (commands, broken data) drops a fresh backpack.
- Placing never writes anything back to the item in hand; only breaking or pick-block copies the
  stored UUID, name and charge onto the stack that leaves the block.
- One block per UUID is enough: only the item is placeable, and a second item with the same UUID is
  just another handle.

The provided assets are the block's own:

- `temp/nitori_backpack.geo.json` → `assets/gensokyolegacy/models/block/nitori_backpack.json`
  (rename the `#1` / particle texture references to `gensokyolegacy:block/nitori_backpack`; strip
  Blockbench-only `format_version` / `groups` if the 1.21.1 loader complains).
- `temp/nitori_backpack.png` → `assets/gensokyolegacy/textures/block/nitori_backpack.png` (64×64).
- Blockstate via datagen (`pvd.horizontalBlock`) pointing at that model; `BackpackBlock` overrides the
  horizontal template's placement facing so the block faces the same direction as the placer (its
  front away from the player), flipped from the template's default. Selection shape covers the body,
  not the protruding straps.
- The item icon is **not** the block render: `temp/nitori_backpack_icon.png` (16×16) →
  `assets/gensokyolegacy/textures/item/backpack/nitori_backpack.png`.
- Item model: `neoforge:separate_transforms` with the generated 16×16 icon as `base` and the
  `block/` model under the `none` perspective, which only the worn layer uses (§14). GUI, hands and
  the dropped item keep the flat icon.

## 8. Concurrency and lifetime invariants

1. Only the server touches storage. The client sees slots, lock mirrors and the item's UUID.
2. `BackpackStorage` is the only source of truth for contents, shared upgrades and gadgets; handlers
   and menus hold a UUID (or a block entity) and re-resolve the object, never a cached list. Handles
   carry only their UUID, flight marker/power and air charge, which stay per-handle (§2.2).
3. Storage mutations are single-slot writes. Facades read/write one slot at a time and never expose
   a mutable list, so a hopper and a menu cannot erase each other's work. Menu adapters write each
   edited slot back through those facades and mark the saved data dirty (§2.4); shared upgrade edits
   go through `BackpackUpgrades` over the same storage; per-handle charge/marker components are
   written only by their owning item tick or block placement/drop path.
4. Two players may open the same storage, and a block plus an item may be used at once: vanilla slot
   sync fans the same live storage out to each menu. Pages are separate menus, so two players can be
   on different pages of one backpack. No player is privileged: `owner` never blocks an edit.
5. Menus revalidate every tick and close when the source item is moved or the block is gone, so a
   stale menu cannot keep writing through a detached handle.
6. A page switch closes and reopens the menu; the storage and the saved data are untouched by that.
7. A UUID rewrite (command/NBT) points the handle at the new storage; nothing migrates the old data.
   The old file becomes an orphan, like a destroyed backpack's.
8. Orphaned storages are kept. `lastAccess` and `owner` exist so a prune can be added later without a
   data migration; v1 has no automatic deletion. Each one is its own file, so that prune is a folder
   scan plus `set(name, null)` and delete (§2.5).

## 9. Files and registrations

| file / class | role |
|---|---|
| `content/attachment/backpack/BackpackStorage` | saved data (one file per UUID): content lists, locks, shared upgrades, tanks, owner, resolve/prune helpers |
| `content/attachment/backpack/BackpackOpenStorage` | open-storage facade: tank columns, doll overlay, enabled-slot relocation, locks, delete and supply lookups |
| `content/attachment/backpack/BackpackMagnet` | upgrade count, range and item-entity pickup for worn/placed backpacks |
| `content/attachment/backpack/BackpackFlight` | iron dragonfly shared-upgrade read, per-handle power drain and fuel refill from the reserved open slot, locked fallback and lava |
| `content/attachment/backpack/BackpackMechanicalArm` | mechanical arm target search, staggered attacks, reference-slot weapon durability, packed client state |
| `content/client/model/IronDragonflyLayer` / `IronDragonflyModel` / `IronDragonflyAnimatable` | geckolib rig on the player's back, spun while flying |
| `content/client/model/MechanicalArmLayer` / `MechanicalArmModel` / `MechanicalArmAnimatable` | up to four geckolib arms around a worn backpack, empty/holding textures and stickout/takeback clips |
| `content/attachment/backpack/BackpackSection` | sizes, menu/handler mapping |
| `content/item/backpack/AbstractBackpackItem` | shared BlockItem use/open/place/tick, kind-parameterised, flight attribute modifiers |
| `content/item/backpack/BackpackSectionHandler` | menu adapter over a section facade |
| `content/item/backpack/BackpackSharedUpgradeHandler` | menu adapter over the shared upgrade row |
| `content/item/backpack/BackpackLockHandler` | read-only lock mirror for hidden menu slots |
| `content/item/backpack/NitoriBackpackItem` / `KappaBackpackItem` | the two item handles; both inherit `Equipable` chest wear from `AbstractBackpackItem` and join `curios:back`, while only Nitori is a doll/ammo supply source |
| `content/item/backpack/BackpackItem` | marker that keeps backpacks out of backpack storage |
| `content/item/backpack/BackpackKind` | Nitori (two pages) or Kappa (open only) |
| `content/item/backpack/BackpackItemHandler` / `KappaBackpackItemHandler` | automation over open storage (54 slots), with the Kappa handler composing the same open slice |
| `content/item/backpack/BackpackPage` | page enum: sections, layout id, lang key |
| `content/item/backpack/BackpackMenu` / `BackpackScreen` / `BackpackSlot` | GUI, page- and kind-parameterised |
| `content/item/backpack/BackpackMenuProvider` | item/block menu provider, `withPage` |
| `content/block/functional/backpack/BackpackBlock` / `BackpackBlockEntity` | placed form, charge and block capability |
| `content/block/functional/backpack/KappaBackpackBlockEntity` | Kappa menu and open-only capability |
| `init/registrate/block/GLBlocks` | block + block entity (the block builder owns the item, so the item entry exists before `GLItems` finishes) |
| `init/registrate/GLMisc` | `NITORI_BACKPACK` menu and the quest tab registration (`QUEST_TAB`, `TAB_REG`) |
| `init/data/GLDataMapGen` | tab order + icon data maps (quest tab only) |
| `init/GensokyoLegacy.registerCapabilities` | item + block entity capabilities |
| `init/data/GLTagGen` | `backpack_upgrade` (shared upgrades and gadgets) |
| `content/item/backpack/GLBackpacks` | `DC_BACKPACK_ID`, generic `DC_FLIGHT_POWER`, `DC_FLIGHT_ENABLED` Unit marker, `DC_AIR_UNITS`, `DC_HOSE_TANK`, `DC_ARM_STATE`, item entry, shared helpers |
| `init/data/GLModConfig` | `dragonflyPowerFactor` server config |
| `init/registrate/GLItems` | creative tab, item model/lang, gadgets, upgrades and `doll_upgrade` |
| `init/data/GLLang` + `src/test/.../lang/zh_cn/` | en/zh keys |

## 10. Assets, datagen and GUI build

- Block model/texture: the `temp/` pair above (moved, not regenerated).
- Item icon: the provided 16×16 `temp/` art (`nitori_backpack_icon.png`, `kappa_backpack_icon.png`).
- GUI: `organize.GUIGenerator` supports both the legacy top/middle/bottom templates and a `base`
  mode. With a top-level `"base"` (`nitori_backpack_panel`, the 219×223 crop of the supplied
  `荷取背包GUI.png` mockup) it draws the base image directly, places each `comp` rect at its center
  offset without the legacy y0/top shift, and packs side sprites into two columns from x=base.w.
  The supplied art on the mockup's right side is cropped verbatim: regular slot (`bp_slot`, 18×18),
  doll slot (`bp_doll`, 18×18), fuel slot (`bp_fuel`, 18×18) and the 18×108 fluid tank column
  (`bp_tank`). The supplied 16×16 button states (`bp_lock_*`, `bp_delete_*`, `bp_storage_*`,
  `bp_function_*`), 16×16 icons (`bp_lock_icon`, `bp_delete_icon`, `bp_locked`), 18×18 dotted red
  lock frame (`bp_lock_frame`) and 7×8 arrows (`bp_fluid_left_*`, `bp_fluid_right_*`) live in
  `src/test/resources/gensokyolegacy/gui/-templates/sprites/`; `info.json` declares their sizes.
  Two templates `container/gensokyolegacy/nitori_backpack.json` and `kappa_backpack.json` carry
  `base`, `height: 223`, the §5.3 comps and the `side` list; the Kappa template adds a `recolor` map
  for the five blue palette colors of the Kappa block texture. Both pages of a kind share its
  generated `nitori_backpack.png` / `kappa_backpack.png` texture and menu_layout JSON; the slot veil,
  tank fluid, lock overlays and sidebar buttons are drawn by the screen, not baked into the textures.
- Tab order and icon: `GLDataMapGen` only registers the quest tab (`golem`) in `L2Tabs.ICON` /
  `L2Tabs.ORDER`. There are no backpack tab tokens, groups or data-map entries; `GLJEIPlugin` has
  no `SideTabProperties` hook.
- Blockstate/model/lang from `runData`; zh_cn stays hand-authored in the split files and is merged
  with `organize.ResourceOrganizer`.
- New lang group `GLLang.Backpack`: item name, page names (`page.open`, `page.secured`, also the menu
  titles), lock/delete mode tooltips, click-to-lock/unlock and locked-target tooltips, fluid
  controls.
- Bump `mod_version` when the feature lands.

## 11. Verification

No JUnit tests exist for this layer; use `runData`, `runClient` and hopper scenarios:

1. Fresh backpack in a chest: first open assigns a UUID, records the owner and shows the open page;
   reopen reads the same storage.
2. Pages: the open page shows Open Storage and the secured page Secured Storage; the storage
   button in the right sidebar (row 1) switches to Secured Storage and is selected while it is open,
   while the function button above it (row 0) switches back to Open Storage. There is no l2tabs tab
   strip and the inventory tabs never list the backpack pages. Each page shows only its own menu,
   and switching pages keeps the carried stack and cursor position. Kappa's storage button is locked
   and cannot reach a secured page. A window resize keeps the current page selected.
3. Hopper: open storage only; locked slots accept only their target (including when empty) and never
   give items to extraction, while unlocked open slots extract normally; secured/upgrade/doll never
   receive automation; tank columns and doll-overlay cells are invisible to insertion and extraction.
4. Two openers of the same UUID (second item or placed block) see each other's changes live, including
   on different pages and shared upgrades/tanks.
5. Move the opened backpack to another slot: the menu closes; contents remain. Switching pages after
   moving it must close instead of reopening.
6. Place, use, break: same UUID, owner, contents, flight power, flight enable marker and air charge;
   shared upgrades and gadgets remain in storage; block capability works for hoppers while placed;
   both backpack blocks face the same direction as the placer (flipped from the horizontal template).
7. Server restart: contents, shared upgrades, tanks, locks, owner and placements persist.
8. Files: the first resolve creates `world/data/nitori_backpack/` and a `<uuid>.dat` inside it (the
   `lastAccess` stamp alone marks it dirty); `/save-all` without a further change leaves its mtime
   unchanged, and one slot change rewrites it once. No file appears for a backpack never resolved.
9. Screen at GUI scale 4 and 3: 219×223 panels fit 240 GUI pixels; every page is the same 223
    tall, so the panel keeps its position when the page changes; the player inventory and labels
    are centered at x=30, the right sidebar rows sit inside the panel at x=199 (y=19+18·row), and
    the cursor stays where the storage button was clicked across a switch; with JEI installed the
    ingredient list stays clear of the panel; on the open page, a locked empty slot shows the veiled
    ghost with the slot-coloured veil, a locked filled slot shows the item in the dotted red
    `bp_lock_frame`, a locked tank shows the `bp_lock_icon` and tooltip line, and the sidebar rows
    never overlap a slot; the upgrade column, open grid, tank fluid/config overlays and doll overlay
    line up with their cells; the Kappa pages use the green recolored texture; the secured page shows
    the shared upgrade column read-only, refusing click, shift-click and swap on those slots; the
    open cell appointed by an installed iron dragonfly shows the supplied `bp_fuel` slot art behind
    its contents or lock ghost, and does not when the cell is disabled by tanks or the doll overlay.
10. Sidebar modes: the lock and delete buttons (x=199 rows 4/5) toggle their modes exclusively and
    draw `bp_lock_icon` / `bp_delete_icon` on the cursor while active. Clicking a filled open slot
    locks it, clicking a locked empty slot unlocks it, clicking a tank toggles its lock, delete mode
    empties the clicked slot or tank, and clicks elsewhere still move items; the 7×8 swap arrows
    still work in every mode. Row 0 is a no-op placeholder with no tooltip, row 1 switches to the
    secured page, and rows 2–3 show `bp_locked` and ignore clicks with no tooltip. On the secured
    page row 0 returns to the open page with the `PAGE_OPEN` tooltip, row 1 shows the selected
    state, row 4 shows `bp_locked` and ignores clicks, and row 5 toggles delete mode; clicking a
    filled secured slot with delete mode active clears it. Taking items out of a locked slot by
    hand works; inserting a non-matching item is refused, and automation cannot extract from it. A
    lock survives emptying and deleting; a tank lock survives clearing and moves with a swap, and a
    locked tank refuses another fluid.
11. `./gradlew runData` and `./gradlew build`; commit generated resources and the merged zh_cn.
12. Dolls: the glove summons worn-backpack doll-section items before inventory dolls only while
    `doll_upgrade` is installed; recall fills free doll slots, and a full inventory with a free doll
    slot still recalls. Installing `doll_upgrade` overlays the bottom-left 4×2 cells and moves any
    items there into remaining open slots or the player; removing the last `doll_upgrade` moves stored
    dolls into the open cells they covered (then any open slot or the player) and returns the cells to
    open storage. A backpack in the
    inventory is storage only and is never a supply source. Duplicate handles on one UUID are not
    searched twice.
13. Doll supply: a hexbrew in open storage is spent before the loadout stack; a heal or core
    talisman refolds a matching paper on its last use; empty open storage falls back to the loadout,
    and a character-owned doll never reads a backpack. Locked open slots are still drained.
14. Projectile: with no ammo in hand or inventory, a bow/crossbow fires from open storage while the
    client still shows the draw; releasing too early consumes nothing, and inventory ammo still wins.
15. Kappa: `/give` one (no recipe, no creative tab); opening shows the open grid with the kappa title;
    its sidebar lock/delete rows and function placeholder work, the storage row is locked and the
    secured page is rejected, and the open section, shared upgrades, tanks and doll overlay work. Its
    item and placed
    block expose 54 open slots (with disabled cells skipped, locked slots insertion-only) to a hopper
    and nothing else; breaking keeps the UUID.
16. Worn render: both a Nitori and a Kappa backpack can be equipped in the chest slot (right-click
    to equip) or the Curios back slot, show on the wearer's back in third person and for other
    players, follow the body when sneaking or swimming, and stay hidden when the wearer is invisible
    (unless glowing). The Curios back slot's visibility toggle hides it. Each draws from its own
    block model under the `none` perspective; neither item is only an icon in hand or GUI. Kappa
    still exposes no doll/ammo supply.
17. Kappa magnet: with 1–5 magnets in the shared upgrade slots a worn or placed backpack pulls
    valid item entities within 8/12/16/20/24 blocks every tick into enabled open storage; items
    beyond the range, invalid contents (such as backpacks) and a full open storage are left in place,
    and a partial stack leaves the remainder on the ground with a 20-tick retry delay. Six or more
    magnets cap at 24 blocks. The item is crafted from an empty upgrade, iron ingot and redstone,
    joins `#gensokyolegacy:backpack_upgrade` and shows its provided 16×16 icon.
18. Gadgets as shared upgrades: place a magnet/dragonfly/air tank in the open page's upgrade column
    and confirm a copied item and the placed block see the same gadget; change it on one handle and
    every handle sees the change. No `backpack_upgrades` component or `backpack_gadget` tag exists.
    With the dragonfly in upgrade index i, the adjacent open slot row i column 0 is its reserved
    slot; a doll overlay over rows 4–5 blocks the reserved slots of upgrade indexes 4–5. Iron
    dragonfly fuel priority is the reserved slot's burnable item, then items matching that slot's
    burnable lock target elsewhere in open storage, then lava. Two players wearing copies each spend
    their own per-handle power and consume their own fuel unit per refuelling event. Removing and
    re-installing the dragonfly keeps leftover flight power and does not consume fuel again; the
    `flight_enabled` Unit marker drops with the upgrade while `flight_power` stays on the handle.
19. Tanks: up to four fluid tank upgrades enable the rightmost columns of the 9×6 open grid, numbered
    left to right; with no mode active, clicking a tank fluid column with a bucket or bottle fills or
    drains that tank and returns the container result; clicking with a stack keeps the remaining
    containers; clicking with an empty hand does nothing. The 7×8 swap arrows below each tank still
    swap tanks in every mode, while the sidebar lock/delete modes toggle a tank lock or empty it.
    Adding a tank relocates items out of newly disabled rightmost columns; removing a tank is refused
    while its dropped rightmost tank holds fluid; hoppers cannot reach tank columns. The fifth fluid
    tank is refused.
20. Doll upgrade: installing one in the shared upgrades adds eight doll slots over the bottom-left
    4×2 open cells; those cells no longer accept ordinary items and items there relocate. Removing the
    last doll upgrade moves stored dolls into the open cells they covered, falling back to any open
    slot or the player, and frees the cells. Open-page shift-click routes dolls to the overlay,
    upgrades to the left column and other valid items to open storage.
21. Mechanical arm: up to four fit in the shared upgrades and the fifth is refused on client and
    server; each arm's reserved open slot (`i * 9`, highlighted by `bp_fuel`) is the weapon it uses,
    and a doll-covered cell makes it bare-handed. With a hostile mob targeting the wearer within three
    blocks, arms aim at candidates within 1.5× attack range (4.5 blocks), and targets within 3 blocks
    trigger the `stickout` pose on 5-tick offsets using the reference weapon's vanilla attack
    interval with a 20-tick minimum, damage, and durability (breaking clears the slot and fires the
    destroy-item hook); the wearer's own mainhand item and attack cooldown are restored after each
    swing. With no target they play `takeback` and fold. Aim rotation lerps on target loss/change and
    locks while the clip plays. The
    arm texture switches between empty and hold with the reference slot. Worn in chest or Curios, the
    arms follow the backpack body transform, hide with an invisible wearer, and two aliases of one
    UUID do not double attack. The placed block has no arm attack.

## 12. Decisions and open questions

Settled:

- Shared upgrade slots are fixed at six and only accept `#gensokyolegacy:backpack_upgrade`
  (`stacking_upgrade`, `fluid_tank`, `fluid_stacking_upgrade`, `doll_upgrade`, `kappa_magnet`,
  `iron_dragonfly`, `air_tank`, `mechanical_arm`). They live in `BackpackStorage.upgrades`, so every
  handle of the UUID shares them, gadgets included; the open page's left column edits that list.
  Upgrades never resize a section.
- There is no gadget page, gadget item component or reserved-slot storage. An upgrade that needs a
  reserved slot uses the adjacent open slot (upgrade index `i` → open row `i`, column 0); a doll
  overlay disabling that cell removes the upgrade's access as if the slot were empty.
- The open grid is 9×6 = 54 slots. Installed fluid tanks disable the rightmost columns (max four);
  `doll_upgrade` overlays and disables the bottom-left 4×2 cells (8 `DOLL` slots). Removing the last
  `doll_upgrade` moves stored dolls into the open cells they covered, then any enabled open slot,
  then the player inventory or the ground; adding a tank or installing the doll upgrade relocates
  items out of newly disabled open slots to remaining enabled slots, then the player inventory or
  the ground.
- No shadow backpack in v1: the placed block is the second handle, and duplicating the item stack still
  aliases contents and shared upgrades (including gadgets) deliberately.
- Automation reaches open storage only; locked open slots accept only their target and are
  insertion-only to automation, while the player's dolls and projectile weapons read open storage
  directly (§3.5).
- One menu and one layout per page, switched by reopening the menu from the right sidebar's
  storage button; storage is unaffected.
- There is no l2tabs tab strip for the backpack: no `BackpackTab`/`BackpackTabData`, no
  `BACKPACK_TABS` group or tokens, no `GLDataMapGen` entries and no JEI `SideTabProperties` hook.
  The `GLMisc` quest tab remains the only l2tabs registration.
- Storage is one `SavedData` per backpack at `world/data/nitori_backpack/<uuid>.dat`, using vanilla's
  dirty flag and never `BaseSavedData` (§2.4); the owner is recorded on first player access.
- The backpack always opens on the open-storage page; the last page is not remembered.
- Locked open slots allow manual extraction but refuse insertion or replacement with a non-matching
  item, and automation cannot extract from them (§4).
- Any player may open, fill, take from and re-lock any backpack; the owner is display-only.
- Locks and deletes are edited through explicit exclusive lock/delete mode buttons in the right
  sidebar (§4.2); a normal click never changes a lock or deletes an item.
- Supply reads only a worn backpack (chest slot or any Curios slot). A backpack in the inventory is
  storage only, and a placed backpack stays a separate handle and is not a remote inventory.
- The Kappa variant is a separate item/block over the same storage, with only the open storage page
  and its sidebar storage button locked. It is wearable in the chest and Curios back slots like
  Nitori's, but remains without doll/ammo supply; it has no recipe or creative-tab entry. Nitori
  sells it for 8 coins, one a day (§13).

Still open:

- More upgrade items beyond the current gadgets and shared upgrades, and more consumers for the
  adjacent reserved open slot.
- Whether locked open slots should also be skipped by the player's doll/projectile supply lookups
  (currently only automation treats locks as insertion-only).

## 13. Kappa backpack

`kappa_backpack` is a second handle on the same saved-data system. It differs from the Nitori
backpack in exactly three places:

- **Open storage only.** `BackpackKind.KAPPA` opens `BackpackPage.OPEN` and
  `BackpackPage.allowed(KAPPA)` permits only `OPEN`; the menu has no secured page. The open page still
  includes the lock/delete modes and the six shared upgrade slots with gadgets, tanks and the
  `doll_upgrade` overlay.
- **No secured page.** `BackpackKind.KAPPA` opens `BackpackPage.OPEN` and
  `BackpackPage.allowed(KAPPA)` permits only `OPEN`; the menu has no secured page. On its open page
  the sidebar storage row draws `bp_locked` and ignores clicks, while lock/delete modes, the six
  shared upgrade slots with gadgets, tanks and the `doll_upgrade` overlay all work. `openLabel()`
  shows the Kappa title.
- **Not a supply source.** Like Nitori's, the Kappa item inherits `Equipable` chest wear from
  `AbstractBackpackItem` and is tagged in `curios:back`, so it wears/renders/ticks shared upgrades in
  both slots. `BackpackAccess` still matches only `NitoriBackpackItem`, so a worn Kappa backpack is
  storage only for dolls and ammo (dolls stored via the overlay are not supplied).

Automation uses `KappaBackpackItemHandler`, which composes the same open handler (54 open slots,
disabled tank/doll cells rejected, locked slots insertion-only).

`BackpackKind` travels with the menu provider and the network payload (one byte before the page
byte), so a Kappa menu is never rebuilt into a two-page one. `KappaBackpackBlockEntity` is a
`@SerialClass` subclass only to override the menu kind and the capability; the stored UUID and name
are the base fields.

There is intentionally no recipe and no creative-tab entry. Nitori sells it for 8 coins under
`nitori/buy_kappa_backpack`, with `maxStock` 1 and a 24000-tick restock, so one per day. She also
sells the `empty_upgrade` crafting base for 1 coin under `nitori/buy_empty_upgrade`, with `maxStock`
8 and the same daily restock. The block is
the same shape and uses `temp/kappa_backpack.png` (64×64) plus `temp/kappa_backpack_icon.png` (16×16).
Its GUI uses the `kappa_backpack` layout/texture, recolored from the Nitori panel and side sprites
with the Kappa block palette.

The advancement chain runs `obtain_nitori_wrench` → `obtain_kappa_backpack` → `obtain_nitori_backpack`,
one page each in the tools guide under `special_tools`. The Patchouli text covers storage, pages and
upgrades in gameplay terms with no mention of saved data: neither page tells the reader how to get
the item. The Kappa page explains opening (hand, inventory, placed), the shared upgrades on the open
page, tanks/doll overlay, the sidebar controls and the sewing-machine copy that shares its space; the
Nitori page introduces it as the upgraded pack and names the extra pages, the sidebar lock/delete
and page buttons, the worn supply, the shared upgrades, tanks, doll overlay and the automation
limits. Both entries have a zh_cn copy under the same book folder.

## 14. Worn rendering

A worn backpack is drawn by `BackpackLayer` (`content/client/model/BackpackLayer.java`), swept over
every `LivingEntityRenderer` whose model is a `HumanoidModel` in `GLClient.addCharacterLayers` —
the same entity-layer path as `TouhouHatLayer` and `IceWingsLayer`. There is no vanilla renderer for
a non-`ArmorItem` in the chest slot, nor a curios renderer for the back slot, so one layer covers
both slots.

- `CuriosManager.getBackpack(entity, true)` returns the chest-slot stack if it is an
  `AbstractBackpackItem`, otherwise the first `AbstractBackpackItem` in Curios whose
  `slotContext().visible()` is true. It reads at draw time and never assigns a UUID.
- The layer enters the wearer's `body` bone with `translateAndRotate`, so the pack follows body
  rotation while sneaking, swimming or elytra-flying, then translates and scales the block model
  onto the back: `translate(0, 0.32, 0.20)` and `scale(0.5, -0.5, -0.5)` in entity model units
  (y down, +z behind the player). The mirrored z puts the block model's front face outward.
- Geometry comes from the item model's `none` perspective (`ItemDisplayContext.NONE`), not from a
  second model copy: `pvd.separate_transforms` points `none` at `block/nitori_backpack` or
  `block/kappa_backpack`, while the base stays the 16×16 icon. `ItemRenderer.renderStatic(...,
  NONE, ...)` applies that perspective and the usual `-0.5` centring; normal contexts never use
  `NONE`, so the icon is unchanged everywhere else.
- Both variants carry the `none` perspective and are wearable: `Equipable` handles the chest slot and
  the generated `curios:back` tag handles Curios, so each draws from its own block model in either
  slot.

## 15. Kappa magnet

`kappa_magnet` is a plain item accepted by the shared upgrade slots through
`#gensokyolegacy:backpack_upgrade`. It is crafted from an empty upgrade, an iron ingot and redstone,
appears in the creative tab, and ships the provided 16×16 icon as
`assets/gensokyolegacy/textures/item/backpack/kappa_magnet.png`.

- Each magnet in the shared upgrade slots adds range; the total item count is capped at five:
  1/2/3/4/5 magnets give 8/12/16/20/24 blocks. More than five stays at 24. Stacks count by total.
- A worn backpack ticks from the item itself, the way a Touhou hat does: `AbstractBackpackItem`
  overrides `inventoryTick` for the chest armor slot (38) and `ICurioItem.curioTick` for a Curios
  slot, and only a `ServerPlayer` runs the scan. Because the upgrade list is shared, two worn aliases
  of one UUID read the same magnets; an item an alias already took is gone, and a partial pickup
  carries the retry stamp, so the overlap costs nothing. A placed backpack ticks because
  `BackpackBlockEntity` implements `TickableBlockEntity`; that ticker runs server-side only around
  the block centre and reads the same shared storage.
- Every tick, `BackpackMagnet` finds non-removed `ItemEntity`s in the spherical range around the
  wearer or block, skipping anything `GLBackpacks.isValidContent` rejects (backpacks, container
  items). Pickup calls `BackpackOpenStorage.insertAnywhere`: enabled open slots merge matching stacks
  first, then take empty slots up to the stack limit, leaving a partial remainder on the item entity.
  Locked slots accept only their target; pickup never touches secured, upgrade or doll storage.
- Any non-empty remainder gets a `gensokyolegacy:magnet_retry` persistent-data timestamp 20 ticks
  ahead, whether the insertion failed outright or only partly fit. Later scans skip those entities
  until the stamp passes, so a full backpack does not rerun the insertion every tick.

## 16. Iron dragonfly

`iron_dragonfly` is a plain item crafted from an empty upgrade, an iron ingot and a phantom membrane,
accepted by the shared upgrade slots through `#gensokyolegacy:backpack_upgrade`. The supplied 16×16
icon is shipped as `assets/gensokyolegacy/textures/item/backpack/iron_dragonfly.png`.

- One in a shared upgrade slot of a worn backpack grants creative flight while it has power. Its
  reserved slot is the adjacent open slot: upgrade index `i` maps to open row `i`, column 0
  (`i * 9`). There is no separate reserved-slot storage and no reserved row in the GUI. If the doll
  overlay covers that open cell (upgrade indexes 4 and 5, rows 4–5), the dragonfly loses access to
  its reserved slot as if the cell were empty. Other gadgets have no fuel consumer.
- Fuel priority when the per-handle power is at zero: (1) one unit from the dragonfly's own reserved
  open slot if it accepts fuel (`getBurnTime(null) > 0`); (2) one unit from an enabled open slot
  elsewhere holding the same item and components as the reserved slot's locked item, when that lock
  target is itself burnable; (3) one millibucket of lava from a fluid tank, worth 20 ticks. Unrelated
  open slots are never drained. A fuel unit buys `round(burnTime * factor)` ticks, where
  `dragonflyPowerFactor` is a synced server config defaulting to 0.5 (at least one tick per unit).
- Remaining power is a generic `long` item component (`gensokyolegacy:flight_power`, absent at zero),
  not saved data, so it can be shared with future features. A separate `gensokyolegacy:flight_enabled`
  Unit component is the synced marker for the flight attribute and the render layer;
  `BackpackFlight.tickWorn` reconciles the marker with shared storage and clears it when no dragonfly
  remains, but preserves `flight_power`. Removing and re-adding the dragonfly therefore resumes with
  the leftover power instead of consuming fresh fuel. `tickWorn`, called from the item's chest/Curios
  tick, removes one tick per tick while `abilities.flying` is true. At zero it refuels even while
  grounded. Refuelling on the ground is what lets a grounded player regain the modifier and take off
  again. The last power tick refuels before it lapses, so a stocked dragonfly never cuts flight for a
  tick. Because only the power and marker are per handle, two worn aliases of one UUID tick and refuel
  independently while consuming one unit from the shared fuel pools per refuelling handle.
- Flight is an `ADD_VALUE` modifier on NeoForge's syncable `CREATIVE_FLIGHT` attribute, supplied by the
  worn stack itself. `AbstractBackpackItem.getDefaultAttributeModifiers(ItemStack)` serves the vanilla
  chest slot from `ItemAttributeModifiers`, and `getAttributeModifiers(SlotContext, id, stack)` serves
  Curios under the slot's own id, the split `WingItem` uses. Both require the flight marker and
  power > 0, so `IPlayerExtension.mayFly()` drops off at zero and vanilla clears `abilities.flying`.
  No mixin or abilities packet is involved; every component write is treated as an equipment change
  and reapplies the modifier. The placed block carries both the power value and the enable marker
  across placement and breaking.
- The render layer uses `BackpackFlight.hasDragonfly` on the client, which reads the synced marker on
  both the chest slot and visible Curios backpacks, so a worn alias in either slot draws the rig
  regardless of power without reading server-side storage.
- The geckolib rig rides the wearer's `body` bone above `BackpackLayer` at `translate(0, 0.5, 0.2)`,
  scaled to 0.2. `IronDragonflyLayer` is swept in with the other humanoid layers in
  `GLClient.addCharacterLayers`, bakes the model and keys animation state per wearer like
  `IceWingsLayer`, and runs the supplied `spin` clip only while flying — holding the upgrade does not
  spin the rotor. Only the owner receives the abilities state, so remote players are approximated as
  flying while airborne and not elytra-flying, in water, on a vehicle or on a climbable.

## 17. Mechanical arm

`mechanical_arm` is a plain item accepted by the shared upgrade slots through
`#gensokyolegacy:backpack_upgrade`, capped at four by `BackpackUpgrades.canSet`. It ships the
provided 16×16 icon as `assets/gensokyolegacy/textures/item/backpack/mechanical_arm.png`, the
supplied geo/animations as `geo/mechanical_arm.geo.json` and
`animations/mechanical_arm.animation.json`, and both arm textures as
`textures/geo/mechanical_arm_empty.png` and `textures/geo/mechanical_arm_hold.png`. `mechanical_arm`
shows its name in en_us/zh_cn and sits in the creative tab. Its full rules, state bits and render
mounts live in `doc/design/item/backpack_upgrades.md`; server logic is `BackpackMechanicalArm` and the
worn tick is called from `AbstractBackpackItem` alongside the other gadgets.

- Each installed arm at upgrade index `i` uses open slot `i * 9` as its reference weapon slot and
  highlights it like the dragonfly's reserved slot. The item is used in place, so damage writes back;
  an empty or doll-covered slot means a bare-handed strike.
- Hostile `Mob`s targeting the wearer within 4.5 blocks (1.5× the 3-block attack range) and in line
  of sight orient the arms; only assigned targets within 3 blocks trigger pulses and attacks. Arms
  pick distinct mobs round-robin from the nearest-first candidate list, so with several targets they
  spread out instead of all hitting the nearest one. Only the primary worn handle of a UUID attacks;
  strikes are staggered by 5 ticks, and each arm's active bit marks only a 5-tick leading pulse so
  its `stickout` clip extends into the hit and `takeback` retracts right after instead of holding
  the extended frame.
- Damage and durability follow the player attack path, using the reference weapon's modifiers,
  enchantments and attack-damage bonus; a breaking weapon fires `onPlayerDestroyItem` and empties the
  slot. The worn stack carries the packed `arm_state` (installed, holding, active bits), the synced
  `arm_items` reference copies and the synced `arm_targets` entity ids as NBT entries for
  `MechanicalArmRenderer` via `MechanicalArmLayer`, which mounts up to four arms around the
  backpack two per side from the chest slot or visible Curios slot. Each arm has its own geckolib
  manager keyed by wearer and upgrade slot, lerps its mount rotation toward its live target in the
  wearer's body frame (or back to the side mount when the target is lost), locks that rotation while
  the arm clip is advancing, and a held-item layer draws the upright reference stack on the
  `Hand_02` palm bone. `MechanicalArmFirstPersonRenderer` draws the same rig in first person on the
  first `RenderHandEvent` of each frame, mounting arms in view space behind the camera and aiming
  with the camera-relative target direction.
