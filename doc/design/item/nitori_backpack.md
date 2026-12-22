# Nitori Backpack (`nitori_backpack`) — UUID-backed shared storage, one menu per page

Status: implemented (v1 + doll/ammo supply + kappa open-only variant + kappa magnet + iron dragonfly +
per-item upgrades). §11 lists the in-game verification pass.

`nitori_backpack` is a Nitori-made backpack that keeps its contents **in world saved data, not in the
item stack**. The item only carries a UUID (`gensokyolegacy:backpack_id`), and the storage behind that
UUID is a `BackpackStorage` saved data of its own, at `world/data/nitori_backpack/<uuid>.dat`. The
item and a placed backpack block are therefore two handles on the same storage object rather than two
copies of an inventory. Upgrades are the exception: they travel with the handle in an item component
(§2.2), so copied handles share contents but not upgrades.

Worn in the chest slot or a Curios slot, the item is also a supply source for dolls and
projectile weapons (§3.5). A backpack merely carried in the inventory is storage only.

The screen has four pages — open storage (default), secured storage, upgrade, doll + consumable — one
menu each, switched through a screen-scoped tab strip (§5.4).

The Kappa backpack (`kappa_backpack`, §13) is the same saved-data storage with only the open section:
no tab strip, no other lists, and no way to obtain it yet.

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
| `OPEN` | 54 | open | indices 27–80 | any valid content (§3.1) |
| `SECURED` | 54 | secured | no | any valid content |
| `UPGRADE` | 9 | upgrade | no | `#gensokyolegacy:backpack_upgrade`, item component (§2.2) |
| `DOLL` | 9 | consumable | no | `DollItem` (includes gadgets) |
| `CONSUMABLE` | 27 | consumable | indices 0–26 | any stackable item (§3.1); locked slots target-only |

Only `CONSUMABLE` and `OPEN` are exposed to automation. Handler index order puts consumables first
because hoppers and most pipes walk slots in index order — that ordering *is* the insertion priority.

Upgrade slots accept `#gensokyolegacy:backpack_upgrade`, currently only the Kappa magnet (§15), and
are **not** part of `BackpackStorage`: each handle carries its own nine slots (§2.2). Doll slots are
the worn doll source and destination for the glove, and consumable slots are the doll's ammo and the
player's projectile reserve (§3.5); neither is part of the doll *loadout*, which stays in `DollData`.
Section sizes are fixed by `BackpackSection`; an upgrade item never resizes storage.

### 2.2 Upgrades travel with the handle

`BackpackUpgradeData` is an item component (`gensokyolegacy:backpack_upgrades`), not storage: two
stacks on the same UUID share their contents but keep separate upgrades. The value is a final class
around two fixed nine-slot lists: `active` is the upgrade row, and `reserved` is the fuel row drawn
under it. Reserved slot i is unlocked only while active slot i holds a matching upgrade; today the
iron dragonfly is the one that uses it (§16):

```java
public final class BackpackUpgradeData {
	private final List<ItemStack> active, reserved;
	private int hashCode;
}
```

- The constructor copies both lists to nine slots, turns a null or empty stack into `EMPTY` and caps
  each stack at 64, so decode and stream decode always yield a full-size, read-only value. The
  accessors expose the immutable lists; a caller that changes a stack copies it first.
- A class, not a record, so the value can cache its hash. `ItemStack` neither overrides `equals` nor
  `hashCode`, so a list of stacks is only as good as its identity hashes; the cache is computed once
  on first use and is safe because the value never changes. `equals` checks the cached hash before
  comparing the lists.
- `GLBackpacks.getUpgrades(stack)` returns `empty()` when the component is absent;
  `setUpgrades` writes a new value, and **removes** the component when both lists are empty so a
  dropped backpack does not carry an empty patch.
- Every edit replaces the whole component value, which is also what makes container broadcast see the
  change.
- The placed block holds its own two lists as `@SerialField`s and moves them in both directions:
  placement copies the item component into the block entity, breaking and pick-block copy the block
  entity back onto the dropped stack (§7). The block copies the component's stacks before storing
  them, so page edits can never mutate the item's component in place. The shared storage never sees
  an upgrade slot; its `list(UPGRADE)` throws.
- The upgrade page edits the item through a buffered `BackpackUpgradeContainer` (vanilla mutates
  container stacks in place, and a component value must stay immutable): the buffer starts as a copy,
  and every `setChanged` writes a fresh `BackpackUpgradeData` with the unchanged `reserved` list. A
  placed block is read and written slot by slot instead, exactly like `BackpackContainer`, so two
  viewers cannot overwrite each other.

### 2.3 `BackpackStorage`

`content/attachment/backpack/BackpackStorage.java` is itself the saved data — one file per backpack
(§2.4) — `@SerialClass`, four `ArrayList<ItemStack>` fields, 27 lock targets and the owner:

```java
@SerialField ArrayList<ItemStack> open = filled(54);
@SerialField ArrayList<ItemStack> secured = filled(54);
@SerialField ArrayList<ItemStack> doll = filled(9);
@SerialField ArrayList<ItemStack> consumable = filled(27);
@SerialField ArrayList<ItemStack> locks = filled(27);   // lock target, EMPTY = unlocked
@SerialField UUID owner = Util.NIL_UUID;
@SerialField String ownerName = "";
@SerialField long lastAccess;
```

- `@OnInject` normalises every list to its section size and replaces nulls with `ItemStack.EMPTY`,
  so a partially written or older entry loads safely.
- Access is `get(section, i)` / `set(section, i, stack)`; `set` writes **one slot in place**. There is
  no list-copy API and no `writeAll`, which is what keeps concurrent handlers honest (§8). The private
  `list(UPGRADE)` throws: upgrades are item-backed (§2.2), so no storage path can reach them.
- `lock(i)` copies the current stack as the target with count 1 and refuses an empty slot;
  `unlock(i)` clears it. `isLocked(i)` is `!locks.get(i).isEmpty()`.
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
| 0–26 | `CONSUMABLE` 0–26 |
| 27–80 | `OPEN` 0–53 |

The handler is a thin view: one `BackpackSection[] slots` mapping plus a storage reference, so the
future consumable-extract handler (also exposing 0–26, extraction enabled) is a subclass with a
different mapping array and no duplicated logic.

### 3.1 Validity

- `isValidContent(stack)`: not a backpack item and
  `stack.getItem().canFitInsideContainerItems()`. This also keeps shulker boxes and other mods'
  container items out.
- `isConsumable(stack)`: `isValidContent(stack) && stack.getMaxStackSize() > 1` — **any stackable
  item**. Consumable slots are the quick-grab section, so anything a player might want to grab in bulk
  qualifies; unstackable tools and armour do not, and nothing needs a tag to extend the set.

### 3.2 Insertion

`insertItem(i, stack, simulate)` is per-slot, as the interface requires. Priority comes from index
order: a caller that walks 0…80 (hopper, most pipes) hits consumables before open storage. A caller
that asks for a specific open index gets that index.

For a consumable slot `i`:

1. If locked, accept only `ItemStack.isSameItemSameComponents(lockTarget(i), stack)`, including when
   the slot is empty. This is the **only** way automation creates a new stack in a consumable slot.
2. If unlocked, accept only when the slot already holds a matching stack (stack filling). An empty
   unlocked consumable slot always rejects.
3. Fill up to `min(64, stack.getMaxStackSize())`; return the remainder.

For an open slot: normal first-empty/fill behaviour over the 54 slots.

Consequences worth keeping in tests:

- 64 bread with 32 in a consumable stack and a locked empty bread slot: 32 fills the stack, 32 goes to
  the locked slot, nothing reaches open storage.
- 64 iron ingots with no consumable stack holding ingots: every consumable slot rejects, so the open
  slots take them; a new ingot stack never appears in a consumable slot.
- 8 pickaxes (unstackable): consumables reject on the max-size check alone; open storage takes them.
- `simulate = true` never mutates a list.

### 3.3 Extraction

`extractItem` serves **open storage only** (indices 27–80). A consumable index returns `EMPTY` and
never mutates, so automation cannot drain reserved stock even when the slot is unlocked. Manual takes
from a locked consumable slot are unaffected: they go through the menu, not this handler (§4).

A second handler that exposes the consumable section for extraction (for a future auto-consumer or a
filtered pipe) is a separate capability instance over the same storage, not a flag on this one. The
doll supply and projectile search below read the section directly on the server instead of going
through a capability.

### 3.4 Limits and client

- `getSlotLimit` is 64; `insertItem` clamps with the incoming stack's own max size.
- Slot counts are fixed; no upgrade changes them in v1.
- The capability is registered for both the item and the block entity. The item provider returns
  `null` when `ServerLifecycleHooks.getCurrentServer()` is null (client) or the stack has no UUID,
  because storage lives on the server and only a player action assigns it. Menus never need a client
  handler: client slots are a `SimpleContainer` synced by vanilla.

### 3.5 Player supply: dolls and ammo

The player's own actions reach a **worn** backpack directly on the server (`BackpackAccess`), never
on the client. Only the chest slot and any Curios slot count; a backpack in the inventory is
storage only and is never a supply source. Two handles on one UUID are searched once.

- **Glove summon** draws `DollItem`s from a worn backpack's `DOLL` section before the player
  inventory. **Recall** (itemize, the stray sweep, deferred `tryItemize`) fills a free `DOLL` slot
  before the inventory, and the free-slot gate counts a free doll slot, so a full inventory no
  longer refuses a recall.
- **Doll supplies** (`DollSupplies`) spend a held hexbrew from `CONSUMABLE` before the loadout when
  a doll throws, and replace a folded talisman that spent its last use with a folded
  `TalismanPaperItem` of the same kind from the same section, for both the heal hand and the core.
  A doll owned by a character has no player owner and keeps the loadout fallback.
- **Projectile search** (`LivingGetProjectileEvent`) offers the first matching `CONSUMABLE` stack
  only when the inventory found no ammo. The slot stack is returned **uncopied**, so vanilla's
  `draw`/`useAmmo` split shrinks it in place: an early bow release (no draw) consumes nothing, and
  no second consumption path is needed. The slot is dirtied before it is handed over so the shrink
  saves. Only the server answers; the client learns the use from the synced using-item flag and
  still plays the draw, so no storage reaches the client.
- Locks are insertion rules, so a reserved consumable slot is drained like any other.

## 4. Consumable slot locking

Locking reserves a consumable slot for the item that was in it when locked; it is the contract that
lets automation refill a known slot and keeps the player's quick-grab stack where it was put.

- A slot can only be locked while it holds an item. `lock(i)` copies the stack (count 1, full
  components) as the target; the slot keeps its contents.
- While locked, **insertion** accepts only the target: manual placement, shift-click and item-handler
  insertion alike. A non-matching item is refused, so a locked slot cannot be replaced by another
  item. An empty locked slot still accepts the target, which is the refill path.
- **Extraction** is unrestricted: the player takes from a locked slot exactly as from an unlocked
  one. Locking is an insertion rule, not a pickup rule, so a locked slot can be drained and refilled.
- Emptying the slot does not unlock it, and the target is not consumed by the player.
- `unlock(i)` clears the target; contents are untouched. Changing the target means unlock and lock
  again.
- The target is compared with `ItemStack.isSameItemSameComponents`.

### 4.1 Lock editor

Lock state is edited in an explicit mode, so a normal click never changes a lock by accident:

- A 20×20 padlock button at (8, 104) on the consumable page (§5.3) toggles
  `BackpackScreen.lockEditor`, a client-side flag: no packet, no menu field. It is off whenever
  a menu opens, including after a page switch, and drawn highlighted while on.
- While the editor is on, a click on a consumable slot toggles that slot's lock instead of moving
  items: locked → unlocked, unlocked and holding an item → locked, unlocked and empty → nothing. A
  locked empty slot therefore reads as "click to remove the lock".
- The click is intercepted in `mouseClicked` before `super` and turned into a menu button id (§4.2);
  left and right click both edit, so items cannot be moved by accident inside the grid. Clicks
  elsewhere in the page still move items, so a player can stage a stack without leaving the mode.
- With the editor on, every consumable slot gets a dimmed neutral outline (locked slots keep their red
  frame) and hovering one reads "click to lock" / "click to unlock".

### 4.2 Toggle without a new packet

`BackpackMenu.clickMenuButton(player, id)` uses the vanilla button packet:

- `id` is the consumable index 0–26. On the server it applies the §4.1 rule to that slot and returns
  true; on the client it only reports that the id is ours. `BaseContainerScreen.click(int)` already
  sends the packet after a true result.
- Page switches use ids `100 + page.ordinal()` (§5.5), so the two id spaces never collide.
- The server does not track the editor flag. Sending a lock id is the same authority as clicking the
  slot, so a client that skips the toggle only edits its own locks.
- No custom packet and no menu data slot.

### 4.3 Showing lock state

The client needs the target to draw the veiled ghost and the red lock frame. The consumable page
appends 27 **inactive mirror slots** after the real ones, one per consumable slot:

- server side the mirror reads `locks.get(i)`; client side it is an ordinary slot copy of a
  `SimpleContainer`.
- `isActive()` is false, so vanilla neither draws nor hit-tests them; `mayPickup`/`mayPlace` are false
  too, and quick-move skips them.
- They are still normal menu slots, so the existing slot sync delivers the targets on open and on
  every change. `locked == target non-empty`, so no separate flag is needed.

### 4.4 Rendering

`BackpackScreen` implements `SlotOverlayScreen.renderSlotBefore`, called from the 1.20.1
`AbstractContainerScreenMixin` at the head of vanilla's private `renderSlot`, so the pass runs
before the real item is drawn. The frame uses the slot's 18×18 rect at
`(x - 1, y - 1)`, the veil the 16×16 item area:

1. locked and empty: draw the mirror stack (`renderFakeItem`, no count) as the target ghost;
2. locked and empty: fill the item area with grey at alpha 0.5 (`0x80808080`) through
   `RenderType.guiOverlay`, so the ghost reads as transparent and reserved rather than as a real stack.
   A plain `fill` uses `RenderType.gui`, which depth-tests; a GUI item renders at a nearer z index, so
   the veil is rejected behind the ghost. The overlay type has no depth test (it is what vanilla uses
   for the slot highlight, and what `HandswapScreen` in L2Backpack uses for this same veil);
3. locked: blit the `lock_frame` side sprite over the 18×18 rect, whether the slot holds an item or
   not. The frame is generated art (`sprites/lock_frame.png`, a red bevel matching the slot sprite),
   not four `fill` lines, so its corners and colours stay in the texture;
4. vanilla draws the actual item, or nothing.

Unlocked slots get no extra pass. The frame is the only always-on cue, so a locked filled slot shows
its real item framed in red, and a locked empty slot shows the veiled target. With the lock editor on,
the neutral outline from §4.1 is drawn on every consumable slot as well.

## 5. One menu per page

`BackpackMenu extends BaseContainerMenu` and `BackpackScreen extends BaseContainerScreen`
are registered once as `GLMisc.NITORI_BACKPACK`, and both take a `BackpackKind` and a
`BackpackPage`. The Kappa variant reuses the same menu and open page with
`BackpackKind.KAPPA`, which suppresses the tab strip (§13).

### 5.1 Why a menu per page

Each page is its own menu and its own `MenuLayoutConfig`. That is more files than one 243-slot menu,
but each piece stays small and uniform:

- a page only adds the slots it shows, so `quickMoveStack`, slot predicates and the layout are
  page-local instead of a 200-line switch over five sections;
- each page gets its own texture and slot grid, so a page never draws slots it does not have;
- no `isActive()` gate, no client-only page field, no slot parked off-panel: every slot in a menu is
  real and visible.

The cost is that switching a tab reopens the menu: the carried stack and the cursor position are saved
and restored around the reopen (§5.5), the screen is rebuilt with the new page selected, and nothing
else observes the switch.
Storage lives outside the menu, so a hopper mid-insert is unaffected.

### 5.2 Slot order

Player inventory is bound first by `BaseContainerMenu` (indices 0–35) in every page, then:

| page | indices | content |
|---|---|---|
| open | 36–89 | `OPEN` 0–53 |
| secured | 36–89 | `SECURED` 0–53 |
| upgrade | 36–44 | `UPGRADE` 0–8 |
| consumable | 36–44 / 45–71 / 72–98 | `DOLL` 0–8 / `CONSUMABLE` 0–26 / lock mirrors 0–26 |

The item handler's 0–80 is independent of these indices; only its mapping array relates them.

Server slots read and write the storage through a `BackpackContainer` facade; client slots read a
`SimpleContainer` of the same size. The upgrade page is the exception: its server container is a
`BackpackUpgradeContainer`, which reads and writes the item component (through a buffer) or the
placed block's lists (§2.2). Slots are **live**, not `ItemHandlerCopySlot`: vanilla's
`broadcastChanges` compares `slot.getItem()` each tick, so a hopper or a second viewer changing the
storage shows up without any custom update path.

`BackpackSlot extends PredSlot` (so `setInputLockPred`/`setPickup` stay available) and adds the
per-section `mayPlace` (§3/§4).

### 5.3 Layouts

Four generated layouts, all 176 wide and 222 tall, player inventory at `getPlInvX() = 8` and
`getPlInvY() = height - 82`:

| layout | content |
|---|---|
| `nitori_backpack_open` | `open` 9×6 at (8, 18) |
| `nitori_backpack_secured` | `secured` 9×6 at (8, 18) |
| `nitori_backpack_upgrade` | `upgrade` 9×1 at (8, 18), hint line at 50 |
| `nitori_backpack_consumable` | `doll` 9×1 at (8, 18), `consumable` 9×3 at (8, 46) |

- Every page is the same 222 tall even where its grid is short (the upgrade page holds one row), so the
  panel, the player inventory and the tab strip keep their screen position when the page changes.
- Player inventory sits at 140 everywhere, hotbar 58 below it; the inventory label is
  `getPlInvY() - 11`.
- Section labels are drawn by `renderLabels` 10 above the grid (first grid at 8 everywhere;
  consumable's second grid at 36). The upgrade page's hidden reserved row has no label.
- The consumable page keeps its lock-editor button (§4.1) at (8, 104), between the grid and the
  inventory label. The screen draws and hit-tests it over the `lock` side sprite; the generator needs
  no comp for it.
- The consumable page's 27 lock mirrors are placed outside the panel (the generator accepts any
  coordinate) because they are never drawn.
- Coordinates are tuned in game; the generator derives the layout JSON from the template, so they are
  never hand-written.

### 5.4 Tab strip

The four pages are real `TabBase` widgets driven by a `TabManager`, on their own tab group. 1.20.1's
l2tabs 0.4.0 only has a global tab registry, which would put these tabs on every container screen, so
`compat/tabs` is a self-contained copy of the 1.21.1 screen-scoped model: `ITabScreen`,
`DelegateTabScreen`, `TabType`, `TabSprites`, `FloatingButton`, `DefaultTabs`, `TabGroupData`,
`TabBase`, `TabGroup`, `TabToken`, `TabManager` and `SideTabProperties`.
The quest tab keeps using the real l2tabs registry.

- `GLMisc.BACKPACK_TABS = new TabGroup<>(TabType.RIGHT, 5, false)` — our own group, so the four tokens
  never appear on the inventory tab strip. A group breaks a page once the running index reaches
  `max - 1`, so `max` is one more than the tabs on a page: `max = 5` puts all four on one page and
  leaves the manager's flip buttons hidden. `enableLast` is false because no token carries the last-tab
  index, so the strip ends on a middle sprite.
- Tokens are registered directly on the group:
  `BACKPACK_TABS.registerTab(() -> (index, token, manager, title) -> new BackpackTab(index, token, manager, title, page), GLLang.Backpack.PAGE_OPEN.get(), () -> Items.BARREL.getDefaultInstance())`
  — the icons are barrel, shulker box, anvil and `GLItems.DOLL::asStack`. They travel on the token
  (`TabToken.icon()`), because 1.20.1 has no l2tabs data-map registry; there is no `GLDataMapGen`
  output.
- `BackpackTab extends TabBase<BackpackTabData, BackpackTab>` binds one `BackpackPage`;
  `BackpackTabData` only supplies `GROUP`, so it is a one-line type. `onTabClicked` asks the screen to
  switch page (§5.5).
- The screen's `init()` builds a fresh `TabManager<>(new DelegateTabScreen(this), new BackpackTabData())`
  and calls `init(this::addRenderableWidget, token)` with the token for `menu.page` (a switch over the
  four `GLMisc` vals), so a resize rebuilds the strip with the current page still selected.
- `FloatingButton` positions each tab from `screen::getGuiLeft` / `screen::getGuiTop`, so tabs move with
  the panel when the screen resizes.
- Rendering is owned by `BackpackScreen`, not a container mixin: `renderBg` calls
  `tabs.renderUnselected(g)` before the panel renderer, so the four unselected tabs are drawn behind
  the panel and their inner 4px overlap is covered, then the panel and lock/button overlays. The widget
  pass draws only the selected tab over the panel. `render` calls `tabs.onToolTipRender(g, mx, my)`
  after `super.render` so hovered tab titles sit above everything.
- `TabType.RIGHT` places the 28×24 sprites at `guiLeft + 172, guiTop + 25 * i`, 4px overlapping the
  panel and 24px past its right edge. The tab sprite PNGs are copied from l2tabs 1.21.1 to
  `assets/gensokyolegacy/textures/gui/sprites/{up,bottom,left,right}/` and drawn through
  `GuiSprites.blit`, since 1.20.1 has no GUI sprite atlas.
- `GLJEIPlugin.registerGuiHandlers` hands JEI a `SideTabProperties` screen handler for
  `BackpackScreen`; `SideTabProperties` widens the panel rect to the strip's edge, so JEI's ingredient
  list is placed beside the tabs instead of over them. The helper only reads the screen's
  `ITabScreen` geometry, so other screens keep JEI's default.

Why the side and not above: a 9×6 grid plus the player inventory needs a 222-tall panel, which
leaves 9px of headroom on a 240-GUI-pixel screen (720p at scale 3), so tabs hanging 24px above the
panel would be clipped. If the pages are ever short enough, `TabType.ABOVE` is a one-value change.

### 5.5 Switching pages

A tab click becomes a menu button id, not a client-side field write:

- `BackpackTab.onTabClicked` → `BackpackScreen.switchPage(page)` → `click(100 + page.ordinal())`.
- `clickMenuButton` on the server rejects the current page and ids outside 100–103; otherwise it
  reopens the menu:
  `ItemStack carried = getCarried(); setCarried(ItemStack.EMPTY); L2ScreenTracker.PACKET_HANDLER.toClientPlayer(new CacheMouseToClient(), player); BackpackMenuProvider.open(sp, provider.withPage(target)); sp.containerMenu.setCarried(carried);`
  That is exactly `CuriosEventHandler.openMenuWrapped`'s idiom, needed because a plain reopen hands the
  carried stack to the inventory menu and the new menu starts with an empty one.
- `CacheMouseToClient` is sent just before `openMenu`, the order `SimpleMenuAction` uses, so
  `MouseCache.onReleaseMouse` re-grabs the cursor where the tab was clicked when the new screen is
  installed instead of leaving the reopened menu with a stale pointer.
- `NetworkHooks.openScreen(sp, provider, writer)` sends the extra data (kind + page bytes), so
  `BackpackMenu.fromNetwork` can read both; a `null` buffer (a path that opens without extra data)
  defaults to Nitori / `OPEN`.
- On the client `clickMenuButton` only returns true for ids 100–103 (the packet does the work), the
  same split as the lock toggle.
- Reopening re-runs the provider, so the item path re-resolves the `PlayerSlot`; if the backpack has
  been moved meanwhile the new menu fails `stillValid` immediately and closes (§5.7).

### 5.6 Shift-click

Routing is by validity inside the current page, so it differs per page:

| page | player → | content → |
|---|---|---|
| open / secured | the page's 54 slots | player inventory |
| upgrade | the 9 upgrade slots (tag only) | player inventory |
| consumable | `DollItem` → doll, stackable → consumable | player inventory |

Within a page, stack-merge first, then the first empty slot. Mirror slots are never quick-moved.
`BaseContainerMenu.quickMoveStack`'s two-range assumption is overridden, since even a single page mixes
three predicates (doll, upgrade, stackable).

GUI shift-click may fill an empty unlocked consumable slot (the player asked for it); only automation
is forbidden from creating those stacks.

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
reconstructed with `withPage` for a tab switch. The click handler already covers any `InvClickItem`, so
no new handler or tag is needed (the backpack is `stacksTo(1)`, so the quick-access tag check never
applies). A backpack inside a chest cannot be right-click-opened: l2menustacker only registers a
source for the player inventory and the ender chest; move it to the player inventory first.

## 7. Placed backpack

`content/block/functional/backpack/` — `BackpackBlock` (`DelegateBlock` with `BlockTemplates.HORIZONTAL`,
custom shape, use methods) and `BackpackBlockEntity extends BaseBlockEntity`.

- The block is the item's own block: `NitoriBackpackItem extends BlockItem`, so placement and breaking
  are vanilla paths. `stacksTo(1)`.
- Placement copies the UUID, custom name and both upgrade lists into the block entity; `ensureUuid`
  runs before `super.useOn`. The block entity stores **only** those: no contents (§2.2).
- `Capabilities.ItemHandler.BLOCK` returns the same handler as the item path, over the block entity's
  UUID. Hoppers can insert into consumable + open and extract from open, exactly as with the item.
- Right-click (any hand, not sneaking) opens the open-storage page; the block entity is the
  `MenuProvider`. Sneaking lets a held item place normally.
- Breaking drops a backpack stack with the same UUID, name and upgrade lists (`getDrops` and
  `getCloneItemStack` read the block entity); the storage is unaffected. A missing block entity
  (commands, broken data) drops a fresh backpack.
- Placing never writes upgrades back to the item in hand; only breaking or pick-block copies them onto
  the stack that leaves the block.
- One block per UUID is enough: only the item is placeable, and a second item with the same UUID is
  just another handle.

The provided assets are the block's own:

- `temp/nitori_backpack.geo.json` → `assets/gensokyolegacy/models/block/nitori_backpack.json`
  (rename the `#1` / particle texture references to `gensokyolegacy:block/nitori_backpack`; strip
  Blockbench-only `format_version` / `groups` if the 1.21.1 loader complains).
- `temp/nitori_backpack.png` → `assets/gensokyolegacy/textures/block/nitori_backpack.png` (64×64).
- Blockstate via datagen (`pvd.horizontalBlock`) pointing at that model; the facing is tuned in game
  because the model's straps decide which side is the back. Selection shape covers the body, not the
  protruding straps.
- The item icon is **not** the block render: `temp/nitori_backpack_icon.png` (16×16) →
  `assets/gensokyolegacy/textures/item/nitori_backpack.png`.
- Item model: `neoforge:separate_transforms` with the generated 16×16 icon as `base` and the
  `block/` model under the `none` perspective, which only the worn layer uses (§14). GUI, hands and
  the dropped item keep the flat icon.

## 8. Concurrency and lifetime invariants

1. Only the server touches storage. The client sees slots, lock mirrors and the item's UUID.
2. `BackpackStorage` is the only source of truth for contents; handlers and menus hold a UUID (or a
   block entity) and re-resolve the object, never a cached list. Upgrades are the exception: they are
   the handle's own data (item component or block entity), never shared (§2.2).
3. Storage mutations are single-slot writes. Nothing reads a list, edits a copy and writes the list
   back, so a hopper and a menu cannot erase each other's work. `BackpackContainer.setChanged` marks
   that backpack's saved data dirty (§2.4). A worn upgrade page is the one buffered write: the
   component is replaced as a whole on every change, which is safe because no other code writes it.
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
| `content/attachment/backpack/BackpackStorage` | saved data (one file per UUID): four content lists, locks, owner, resolve/prune helpers, open insertion |
| `content/attachment/backpack/BackpackMagnet` | upgrade count, range and item-entity pickup for worn/placed backpacks |
| `content/attachment/backpack/BackpackFlight` | iron dragonfly upgrade read, power drain and fuel refill from the matching reserved slot |
| `content/client/model/IronDragonflyLayer` / `IronDragonflyModel` / `IronDragonflyAnimatable` | geckolib rig on the player's back, spun while flying |
| `content/attachment/backpack/BackpackSection` | sizes, menu/handler mapping |
| `content/item/backpack/AbstractBackpackItem` | shared BlockItem use/open/place/tick, kind-parameterised; ticks `BackpackFlight.tickWorn` from chest and Curios slots |
| `content/item/backpack/BackpackUpgradeData` | the two nine-slot upgrade lists in one item component |
| `content/item/backpack/BackpackUpgradeContainer` | both upgrade rows: buffered over the item, live over a block entity |
| `content/item/backpack/NitoriBackpackItem` / `KappaBackpackItem` | the two item handles; Nitori is `Equipable`, Kappa is not |
| `content/item/backpack/BackpackItem` | marker that keeps backpacks out of backpack storage |
| `content/item/backpack/BackpackKind` | Nitori (tabbed) or Kappa (open-only) |
| `content/item/backpack/BackpackItemHandler` / `KappaBackpackItemHandler` | automation over consumable + open, or open only |
| `content/item/backpack/BackpackPage` | page enum: sections, layout id, lang key |
| `content/item/backpack/BackpackMenu` / `BackpackScreen` / `BackpackSlot` / `BackpackContainer` | GUI, page- and kind-parameterised |
| `content/item/backpack/BackpackTab` / `BackpackTabData` | one tab widget bound to a page, and its group data |
| `content/item/backpack/BackpackMenuProvider` | item/block menu provider, `withPage` |
| `content/block/functional/backpack/BackpackBlock` / `BackpackBlockEntity` | placed form, upgrade lists and block capability |
| `content/block/functional/backpack/KappaBackpackBlockEntity` | open-only menu and capability |
| `init/registrate/block/GLBlocks` | block + block entity (the block builder owns the item, so the item entry exists before `GLItems` finishes) |
| `compat/tabs/*` | self-contained 1.20.1 copy of the 1.21.1 screen-scoped tab group/manager/widget model |
| `init/registrate/GLMisc` | `NITORI_BACKPACK` menu, `BACKPACK_TABS` group and the four tokens (with their icons) |
| `init/GensokyoLegacy.registerCapabilities` | item + block entity capabilities |
| `init/data/GLTagGen` | `backpack_upgrade` (Kappa magnet, iron dragonfly) |
| `content/item/backpack/GLBackpacks` | `DC_BACKPACK_ID`, `DC_BACKPACK_UPGRADES`, `DC_FLIGHT_POWER`, item entry, shared helpers |
| `init/data/GLModConfig` | `dragonflyPowerFactor` server config |
| `init/registrate/GLItems` | creative tab, item model/lang, Kappa magnet and iron dragonfly |
| `init/data/GLLang` + `src/test/.../lang/zh_cn/` | en/zh keys |

## 10. Assets, datagen and GUI build

- Block model/texture: the `temp/` pair above (moved, not regenerated).
- Item icon: the provided 16×16 `temp/` art (`nitori_backpack_icon.png`, `kappa_backpack_icon.png`).
- GUI: `organize.GUIGenerator` is used **unchanged** — 176-wide panels are exactly its supported
  shape. Add `lock` (the editor button's padlock icon, drawn with `getSide("lock")`) and `lock_frame`
  (the 18×18 locked-slot frame, drawn per locked slot) side sprites to
  `src/test/.../gui/-templates/info.json` and the consumable template's `side` list, and four templates
  `container/gensokyolegacy/nitori_backpack_{open,secured,upgrade,consumable}.json` with the §5.3
  comps (`height` plus `open`/`secured`/`upgrade`/`doll`/`consumable`). The four textures and the four
  `menu_layout` JSONs come from the generator; the slot veil is drawn by the screen, not baked into the
  textures.
- Tab sprites: 24 PNGs copied from l2tabs 1.21.1 to
  `src/main/resources/assets/gensokyolegacy/textures/gui/sprites/{up,bottom,left,right}/`; icons live
  on the token suppliers in `GLMisc`, so no datagen output is needed for tabs.
- Blockstate/model/lang from `runData`; zh_cn stays hand-authored in the split files and is merged
  with `organize.ResourceOrganizer`.
- New lang group `GLLang.Backpack`: item name, page names (`page.open`, `page.secured`,
  `page.upgrade`, `page.consumable`, also the tab titles), lock/unlock and locked-target tooltip,
  upgrade hint.
- Bump `mod_version` when the feature lands.

## 11. Verification

No JUnit tests exist for this layer; use `runData`, `runClient` and hopper scenarios:

1. Fresh backpack in a chest: first open assigns a UUID, records the owner and shows the open page;
   reopen reads the same storage.
2. Tabs: the four tabs show their data-map icons and page order, the inventory tab strip does **not**
   show them, each page shows only its own menu, and switching pages keeps the carried stack. A
   window resize keeps the current page selected.
3. Hopper: consumable first, only stack filling; locked slot refills from empty; iron ingots and
   pickaxes behave as in §3.2; secured/upgrade/doll never receive automation; extraction takes **only**
   from open storage.
4. Two openers of the same UUID (second item or placed block) see each other's changes live, including
   on different pages.
5. Move the opened backpack to another slot: the menu closes; contents remain. Switching pages after
   moving it must close instead of reopening.
6. Place, use, break: same UUID, owner, contents and upgrade lists; block capability works for
   hoppers while placed.
7. Server restart: contents, locks, owner and placements persist.
8. Files: the first resolve creates `world/data/nitori_backpack/` and a `<uuid>.dat` inside it (the
   `lastAccess` stamp alone marks it dirty); `/save-all` without a further change leaves its mtime
   unchanged, and one slot change rewrites it once. No file appears for a backpack never resolved.
9. Screen at GUI scale 4 and 3: 176-wide panels plus the right tab strip fit 240 GUI pixels; every
   page is the same 222 tall, so the panel and the strip keep their position when the page changes; the
   cursor stays where the tab was clicked across a switch; with JEI installed the ingredient list stays
   clear of the strip; on the consumable page, a locked empty slot shows the veiled ghost, a locked
   filled slot shows the item with a red frame, and the editor button does not overlap a slot.
10. Lock editor: the button toggles the mode; clicking a filled slot locks it, clicking a locked empty
    slot unlocks it, clicks inside the grid never move items while it is on, clicks off the grid
    still do. Taking items out of a locked slot works; inserting a non-matching item is refused.
11. `./gradlew runData` and `./gradlew build`; commit generated resources and the merged zh_cn.
12. Dolls: the glove summons worn-backpack doll-section items before inventory dolls; recall fills
    free doll slots, and a full inventory with a free doll slot still recalls. A backpack in the
    inventory is storage only and is never a supply source. Duplicate handles on one UUID are not
    searched twice.
13. Doll supply: a hexbrew in the consumable section is spent before the loadout stack; a heal or
    core talisman refolds a matching paper on its last use; an empty section falls back to the
    loadout, and a character-owned doll never reads a backpack.
14. Projectile: with no ammo in hand or inventory, a bow/crossbow fires from the consumable section
    while the client still shows the draw; releasing too early consumes nothing, and inventory ammo
    still wins.
15. Kappa: `/give` one (no recipe, no creative tab); opening shows the open grid with the kappa label
    and no tab strip, the open section works, and the other sections stay untouched. Its item and
    placed block expose 54 open slots to a hopper and nothing else; breaking keeps the UUID.
16. Worn render: a Nitori backpack shows on the wearer's back in third person and for other players
    whether it is in the chest slot or the visible Curios back slot, follows the body when sneaking
    or swimming, and stays hidden when the wearer is invisible (unless glowing). The Curios back
    slot's visibility toggle hides it. A Kappa backpack forced into either slot draws from its own
    block model; neither item is only an icon in hand or GUI.
17. Kappa magnet: with 1–5 magnets in the upgrade section a worn or placed backpack pulls valid
    item entities within 8/12/16/20/24 blocks every tick into open storage; items beyond the range,
    invalid contents (such as backpacks) and a full open storage are left in place, and a partial
    stack leaves the remainder on the ground with a 20-tick retry delay. Six or more magnets cap at
    24 blocks. The item has no recipe, joins `#gensokyolegacy:backpack_upgrade` and shows its
    provided 16×16 icon.
18. Per-item upgrades: fill the upgrade page, copy the backpack in creative and confirm the copy
    carries the same lists; change the copy's magnets and the original keeps its own; place a loaded
    backpack and confirm the block's upgrade page shows the lists while the item in hand does not
    change; break it and confirm the dropped stack gets them back. With an empty upgrade page the
    stack carries no `backpack_upgrades` component (`/data get entity @s SelectedItem`), and the
    reserved row on the upgrade page stays hidden.

## 12. Decisions and open questions

Settled:

- Upgrade slots are fixed at nine and only accept `#gensokyolegacy:backpack_upgrade`; the first
  upgrade is the Kappa magnet (§15), which never resizes a section. An upgrade item never resizes
  sections; the five sizes are fixed.
- Upgrades belong to the handle, not to the UUID: they live in the `backpack_upgrades` item component
  and in the placed block entity, so copied handles share contents but not upgrades (§2.2).
- The second nine-slot list `reserved` is the fuel row of the upgrade page. Slot i is gated by the
  upgrade in active slot i; without a matching upgrade it cannot accept or give anything.
- No shadow backpack in v1: the placed block is the second handle, and duplicating the item stack still
  aliases contents deliberately (never upgrades).
- Automation extracts from open storage only; consumable slots are insertion-only to the handler,
  while the player's dolls and projectile weapons read them directly (§3.5).
- Consumable slots take any stackable item; no tag, no food/potion list.
- One menu and one layout per page, switched by reopening the menu; storage is unaffected.
- Pages are `TabBase` widgets on a backpack-owned screen-scoped `TabGroup` (self-contained
  `compat/tabs`, copied from l2tabs 1.21.1); the four tokens carry their own icons and are only built
  by `BackpackScreen`.
- Storage is one `SavedData` per backpack at `world/data/nitori_backpack/<uuid>.dat`, using vanilla's
  dirty flag and never `BaseSavedData` (§2.4); the owner is recorded on first player access.
- The backpack always opens on the open-storage page; the last page is not remembered.
- Locked consumable slots allow manual extraction but refuse insertion or replacement with a
  non-matching item (§4).
- Any player may open, fill, take from and re-lock any backpack; the owner is display-only.
- Locks are edited through an explicit lock-editor toggle on the consumable page (§4.1); a normal
  click never changes a lock.
- Supply reads only a worn backpack (chest slot or any Curios slot). A backpack in the inventory is
  storage only, and a placed backpack stays a separate handle and is not a remote inventory.
- The Kappa variant is a separate item/block over the same storage, open-only and not wearable; it
  has no recipe or creative-tab entry. Nitori sells it for 8 coins, one a day (§13).

Still open:

- More upgrade items beyond the Kappa magnet and the iron dragonfly, and more consumers for the
  reserved row.
- Whether the lock editor should also cover the other pages (v1: consumable slots only).

## 13. Kappa backpack

`kappa_backpack` is a second handle on the same saved-data system. It differs from the Nitori
backpack in exactly three places:

- **Open section only.** `BackpackKind.KAPPA` opens `BackpackPage.OPEN`; the menu adds only
  `BackpackSection.OPEN` and the page-button branch is rejected, so no other list is ever read or
  written. No locks, no doll/consumable, no upgrade.
- **No tabs.** `BackpackScreen.init` skips the `TabManager` when `kind.tabbed()` is false, so the
  screen is the panel, the open grid and the player inventory. It reuses the
  `nitori_backpack_open` layout and texture; there is no separate layout, and the open-grid label is
  the Kappa title instead of "Open Storage".
- **Not wearable and not a supply source.** `KappaBackpackItem` is not `Equipable`, is not in
  `curios:back`, and `BackpackAccess` only matches `NitoriBackpackItem`. Placed or carried, it is
  storage only.

Automation uses `KappaBackpackItemHandler`, which maps all 54 slots to `BackpackSection.OPEN`. The
Nitori handler's consumable slice does not exist here, so a hopper can never touch a list the Kappa
backpack does not show.

`BackpackKind` travels with the menu provider and the network payload (one byte before the page
byte), so a Kappa menu is never rebuilt into a tabbed one. `KappaBackpackBlockEntity` is a
`@SerialClass` subclass only to override the menu kind and the capability; the stored UUID and name
are the base fields.

There is intentionally no recipe and no creative-tab entry. Nitori sells it for 8 coins under
`nitori/buy_kappa_backpack`, with `maxStock` 1 and a 24000-tick restock, so one per day. The block is
the same shape and uses `temp/kappa_backpack.png` (64×64) plus `temp/kappa_backpack_icon.png` (16×16).

The advancement chain runs `obtain_nitori_wrench` → `obtain_kappa_backpack` → `obtain_nitori_backpack`,
one page each in the tools guide under `special_tools`. The Patchouli text covers storage and pages
only, in gameplay terms with no mention of saved data: neither page tells the reader how to get the
item, and the Nitori page leaves the upgrade section out. The Kappa page explains opening (hand,
inventory, placed) and the sewing-machine copy that shares its space; the Nitori page introduces it
as the upgraded pack and only names what it adds: the extra pages, the lock editor, the worn supply,
the inherited Open Storage and the automation limits (dolls and secured storage stay out of reach).
Both entries have a zh_cn copy under the same book folder.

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
- Both variants carry the `none` perspective. Kappa is still not `Equipable` and not in
  `curios:back`, so it is not wearable in play; if a command forces it into a slot it renders from
  the Kappa model instead of showing nothing.

## 15. Kappa magnet

`kappa_magnet` is the first backpack upgrade, a plain item accepted by the upgrade page through
`#gensokyolegacy:backpack_upgrade`. It has no recipe yet, appears in the creative tab, and ships the
provided 16×16 icon as `assets/gensokyolegacy/textures/item/kappa_magnet.png`.

- Each magnet in the handle's upgrade list adds range; the total item count is capped at five:
  1/2/3/4/5 magnets give 8/12/16/20/24 blocks. More than five stays at 24. Stacks count by total.
- A worn backpack ticks from the item itself, the way a Touhou hat does: `AbstractBackpackItem`
  overrides `inventoryTick` for the chest armor slot (38) and `ICurioItem.curioTick` for a Curios
  slot, and only a `ServerPlayer` runs the scan. Because upgrades are per handle, two worn aliases of
  one UUID each scan with their own magnets; an item an alias already took is gone, and a partial
  pickup carries the retry stamp, so the overlap costs nothing. A placed backpack ticks because
  `BackpackBlockEntity` implements `TickableBlockEntity`; that ticker runs server-side only around
  the block centre and is independent of the worn copies.
- Every tick, `BackpackMagnet` finds non-removed `ItemEntity`s in the spherical range around the
  wearer or block, skipping anything `GLBackpacks.isValidContent` rejects (backpacks, container
  items). Pickup calls `BackpackStorage.insertOpen`: open slots merge matching stacks first, then
  take empty slots up to the stack limit, leaving a partial remainder on the item entity. Pickup
  never touches secured, doll or consumable storage, nor the handle's upgrade list.
- Any non-empty remainder gets a `gensokyolegacy:magnet_retry` persistent-data timestamp 20 ticks
  ahead, whether the insertion failed outright or only partly fit. Later scans skip those entities
  until the stamp passes, so a full backpack does not rerun the insertion every tick.

## 16. Iron dragonfly

`iron_dragonfly` is the second upgrade, also a plain item with no recipe yet, accepted by the upgrade
page through the same `#gensokyolegacy:backpack_upgrade` tag. The supplied 16×16 icon is shipped as
`assets/gensokyolegacy/textures/item/iron_dragonfly.png`.

- One in an active upgrade slot of a worn backpack grants creative flight while it has power. The same
  index in the `reserved` row becomes its fuel slot: a slot can only accept fuel if that exact index
  holds the dragonfly, and the item tick only burns the fuel in that same index. Other upgrades have
  no fuel consumer, and the Kappa magnet's row stays inert.
- The upgrade page keeps the reserved row under the active row as a second, hidden `slot` comp in the
  same layout: the comp locates the slots but is not baked into the panel texture, and the row carries
  no label. A slot is drawn only while its matching active slot holds the dragonfly, and `isActive()`
  matches, so locked slots are absent from rendering, hit-testing and tooltips rather than greyed. The
  predicate is `getBurnTime(null) > 0` plus that upgrade, so any fuel item fits and nothing else does.
- Remaining power is a `long` item component (`gensokyolegacy:flight_power`), not saved data, so the
  worn stack can gate flight on both client and server. `BackpackFlight.tickWorn`,
  called from the item's chest/Curios tick, removes one tick per tick while `abilities.flying` is true.
  At zero it refuels even while grounded: one fuel unit buys `round(burnTime * factor)` ticks, where
  `dragonflyPowerFactor` is a synced server config defaulting to 0.5 (at least one tick per unit).
  Refuelling on the ground is what lets a grounded player regain flight and take off again.
  The last power tick refuels before it lapses, so a stocked dragonfly never cuts flight for a tick.
- The matching consumable slot is drained first when it holds the same item as the fuel slot; only
  when no consumable stack matches does the reserved stack itself shrink.
- 1.20.1 has no `CREATIVE_FLIGHT` attribute, so flight is enforced on the server by
  `BackpackFlight.tickPlayer` from `BackpackEventHandlers.onPlayerTick`. While `hasDragonflyPower` is
  true (a worn chest or Curios backpack has the upgrade and power > 0) it sets `abilities.mayfly` and
  records ownership with the persistent boolean `gensokyolegacy:dragonfly_flight`; it only revokes
  `mayfly`/`flying` when that flag says this mod granted them, so creative, spectator and other mods'
  flight are left alone. Creative and spectator players are skipped and the flag is cleared. The placed
  block carries the charge across placement and breaking.
- The render layer uses `BackpackFlight.hasDragonfly` on the client to check both the chest slot and
  visible Curios backpacks, so a worn alias in either slot draws the rig regardless of power.
- The geckolib rig rides the wearer's `body` bone above `BackpackLayer` at `translate(0, 0.5, 0.2)`,
  scaled to 0.2. `IronDragonflyLayer` is swept in with the other humanoid layers in
  `GLClient.addCharacterLayers`, bakes the model and keys animation state per wearer like
  `IceWingsLayer`, and runs the supplied `spin` clip only while flying — holding the upgrade does not
  spin the rotor. Only the owner receives the abilities state, so remote players are approximated as
  flying while airborne and not elytra-flying, in water, on a vehicle or on a climbable.
