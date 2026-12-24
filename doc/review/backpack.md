# Backpack fluid tank / stacking upgrade review

Scope: uncommitted state on top of `0f7cd257a upgrade init`, focusing on `BackpackFluids`,
`BackpackTankHandler`, `BackpackFluidHandler`, the stacking upgrade, section/upgrade facades and
the menu/item handlers.

Status: all findings addressed; the review below is kept as the finding record. The later layout and
shared-upgrade refactor is recorded at the end.

## Resolution and architecture

- `BackpackStorage` is persistence/query only: serialized fields are private and raw section,
  shared-upgrade, tank and lock reads/writes are package-private copies-on-write, reachable only by
  the facades in `content.attachment.backpack`.
- `BackpackSectionStorage` owns shared section reads, limits, menu writes, automation insertion and
  removal; `BackpackOpenStorage` adds tank columns, the doll overlay, magnet insertion and relocation;
  `BackpackSecuredStorage`, `BackpackConsumableStorage` (locks/consumption) and
  `BackpackDollStorage` (gated by `doll_upgrade`) add their own rules.
- `BackpackUpgrades` owns shared upgrade transition validation (tag, max four tanks, dropped-tank
  emptiness, doll-upgrade removal gate, stacking removal gate), partial stack removal, tank/lock
  trimming and relocation triggering. `BackpackFluids` is the tank facade (fill/drain uniqueness,
  container processing, lock/swap/clear actions, worn tick).
- Menus and item/fluid handlers are thin adapters over these facades. Menu slots are
  `ItemHandlerCopySlot`s over `IItemHandlerModifiable` adapters (`BackpackSectionHandler`,
  `BackpackSharedUpgradeHandler`, `BackpackUpgradeHandler`, `BackpackLockHandler`); client slots
  use an empty `ItemStackHandler` filled by vanilla menu sync. Adapters read copies, validate every
  write through the facades and skip no-op writes with `ItemStack.matches`.
- Fix mapping: #1/#2/#3 open column, tank/doll-overlay disabling, tank clicking and relocation rules
  live in `BackpackOpenStorage`/`BackpackMenu`; #4/#5 drain and uniqueness rules live in
  `BackpackFluids`/`BackpackTankHandler`; #6/#7/#8 upgrade validation, trimming and copy-on-write
  slot adapters live in `BackpackUpgrades` and the menu handlers; #9 stack limits share
  `BackpackStacking.slotLimit`; #10 tank clicking processes one carried item through
  `BackpackFluids.processContainer` and never overwrites another slot; #11 null guards live in
  `BackpackUpgrades`/`BackpackFluids`; #12 water extinguish clears the fire flag on the first worn
  alias and flight power/fuel are per-handle like magnet scans (documented in the design docs);
  #13 compile fix resolved.

## Critical

### 1. Tank interaction uses the displayed tank index
Tank input/output item slots were removed in favour of clicking the tank column. The screen
resolves the hovered tank over the `fluid` comp with column `8 - tankCount + i` (open grid
`BackpackOpenStorage.COLUMNS = 8`) and sends `TANK_CLICK + i`; the server checks the tank count and
runs `BackpackFluids.processContainer` on that index. Filling and emptying therefore work at every
tank count, with no hidden slots to index out of step. The config panel occupies generated y 108
(open row 5), below the five fluid-rendering rows.

### 2. `relocateOpenItems()` uses row-major linear range instead of tank columns
The original relocation treated slots `54 - 6 * count .. 53` as removed columns. Open storage is
row-major with 8 columns (`index = col + row * 8`, 48 slots), so tank columns are every
`col >= 8 - count` across all six rows; the old range mixed valid item columns and hidden tank
columns and could merge items into tank columns.

Fix: `BackpackOpenStorage.relocateDisabledColumns` iterates disabled columns by `index % 8`, merges
only into enabled columns and runs when the tank count increases at the storage transition with the
acting player available, not from a broadcast. `doll_upgrade` installation disables the bottom-left
4×2 cells and triggers the same relocation; the open page also calls relocation when built.
Decreasing the tank count only frees columns; removing the doll upgrade frees the bottom-left cells
and moves any stored dolls into those cells (then any open slot, player or ground).

### 3. Open storage insertion ignores disabled columns
The old `BackpackStorage.insertOpen()` path is gone. `BackpackOpenStorage.insertAnywhere` shares
`BackpackOpenStorage.enabled(slot, tankCount, dollUpgrade)` with automation, so magnet pickup never
inserts items into hidden tank columns or doll-overlay cells. `BackpackSectionHandler` and
`OpenSectionHandler` also read/write through the same facade, and `OpenSectionHandler.getSlotLimit`
returns 0 on disabled slots.

### 4. `BackpackFluidHandler.drain(int)` can mix different fluids
The loop drains by tank order, so `drain(200)` over 100 mB water + 100 mB lava could return 200 mB
water. `BackpackFluids.drainAny(int)` stops when the next non-empty tank holds a different fluid,
and `drainAny(FluidStack)` stops at the matching fluid, so one result never mixes fluids.

### 5. The "no two tanks of one backpack hold the same fluid" invariant is bypassable
`BackpackTankHandler.fill` routes through `BackpackFluids.fill`/`canFill`, which enforces the lock,
same-fluid and `duplicateFluid` rules, and `isFluidValid` uses the same check. Tank clicking calls
`BackpackFluids.processContainer` over that handler, so no path can create a second tank holding the
same fluid.

### 6. Upgrade removal gate is count-unaware and leaves stale locks
`BackpackUpgrades.maxRemovable` finds the largest removable count, `canSet` computes the resulting
tank and stacking totals (and whether any `doll_upgrade` remains) from the replacement stack, checks
the four-tank cap, dropped-tank emptiness, tank capacity after stacking changes and oversized stacks,
and `set` trims fluid and lock state for dropped rightmost tanks and moves stored dolls into open
storage when the last doll upgrade is removed. Shared upgrades live in `BackpackStorage.upgrades`, so all handles see the
same six slots. `BackpackSharedUpgradeHandler` and `SharedUpgradeSlot` both cap partial removal, so
splitting one tank or stacking upgrade works when the remaining state is valid instead of refusing
the whole stack.

### 7. Stacking upgrade removal can leave oversized item stacks
Removing a stacking upgrade checks `hasOversizedWithoutStacking` over open, secured and consumable
sections and refuses the removal, so no stored stack is left above its non-stacking limit. Doll slots
never stack under the upgrade. Menu slots and automation also share `BackpackStacking.slotLimit`, so
oversized stacks cannot be created without the upgrade.

### 8. Live `ItemStack` mutation bypasses container guards
`BackpackStorage` raw access and the section/upgrade facades return copies. Menu handlers write
through `setStackInSlot`/`insertItem`/`extractItem` into the facades, and `ItemHandlerCopySlot`
caches the copy vanilla mutates and writes it back after `setChanged()`. `BackpackSharedUpgradeHandler`
writes shared upgrades through `BackpackUpgrades`; `BackpackUpgradeHandler` replaces the whole
`BackpackUpgradeData` component or writes the block-entity gadget slot. No-op writes are skipped with
`ItemStack.matches`, so vanilla in-place mutation cannot bypass validation.

### 9. Automation stack limits are inconsistent / bypassable
All write paths use `BackpackStacking.slotLimit` (section `setInserted`, `insert`, and
`BackpackOpenStorage.extract` clamps oversized stacks), and `BackpackSlot` overrides
`getMaxStackSize(ItemStack)` plus `tryRemove` to enforce the item's own limit when stacking is
installed. `BackpackItemHandler` stays a composite mapping over `OpenSectionHandler` and
`ConsumableSectionHandler`.

### 10. Tank container processing must handle one carried item
Tank clicking processes exactly one item through `BackpackFluids.processContainer` using
`FluidUtil.tryEmptyContainer` / `tryFillContainer` with `FluidActionResult`. The result replaces the
carried item when its stack count is one; for a larger carried stack one item is consumed and the
result is returned to the player's inventory. No container slot is overwritten, and a success that
produces an empty result is still honoured via `FluidActionResult.isSuccess()`.

### 11. `stackingCount(null)` NPE
`BackpackUpgrades.stackingCount`, `BackpackFluids.stackingCount` and `maxCapacity` guard null
storage (returning 0), and `BackpackMenu.tankCapacity()` uses that guarded path.

### 12. Duplicate worn aliases drain fluid twice
`BackpackFluids.worn()` deduplicates by UUID, but `AbstractBackpackItem.inventoryTick()` (chest slot)
and `curioTick()` both call `BackpackFluids.tickWorn` / `BackpackFlight.tickWorn` on the same UUID
when aliases are worn in chest + curio. Water fire-extinguishing clears the wearer's fire ticks, so
the first alias extinguishes and the second sees no fire and spends no second millibucket. Gadget rows
and flight power/fuel stay per-handle like magnet scans; shared upgrades, tanks and doll storage live
in `BackpackStorage` and are shared across aliases. The design docs document this intentional
behaviour.

### 13. Uncommitted diff
Resolved: `KappaBackpackItemHandler` takes only `(MinecraftServer, UUID)`; the stale
`BackpackStacking.hasUpgrade(...)` argument is not used by `KappaBackpackBlockEntity.getItemCap()`,
which constructs `new KappaBackpackItemHandler(server, uuid)`.

## Post-review layout and shared-upgrade refactor

The backpack layout was later tightened and shared upgrades moved into storage:

- Sections: `OPEN` is 48 (8 columns × 6 rows), `UPGRADE` is 6, `DOLL` is 8; `SECURED` stays 54 and
  `CONSUMABLE` stays 27.
- Open page: screen column 0 holds the six shared upgrade slots; screen columns 1–8 hold the 48 open
  slots. `doll_upgrade` overlays screen columns 1–4 rows 4–5 (8 doll slots), disabling the matching
  bottom-left 4×2 open cells; removing the last `doll_upgrade` moves stored dolls into the cells
  they covered, then any open slot, player or ground. Installing it relocates items out of newly
  disabled cells.
- Tanks occupy the rightmost open columns, at most four. `BackpackOpenStorage.COLUMNS = 8` and the
  tank column formula is `8 - tankCount + i`; fluid rendering spans rows 0–4 with the config panel
  at row 5. `BackpackStorage.TANK_SLOTS = 4` and `BackpackUpgrades.MAX_TANKS = 4`.
- Shared upgrades (`stacking_upgrade`, `fluid_tank`, `fluid_stacking_upgrade`, `doll_upgrade`) live
  in `BackpackStorage.upgrades` and are shared across handles. Gadgets (`kappa_magnet`,
  `iron_dragonfly`, `air_tank`) stay in the item component/placed block entity per handle.
- The dedicated gadget page keeps 9 active + 9 hidden reserved fuel slots. The open page's left
  column holds the six shared upgrade slots; there is no separate upgrade page. The consumable page
  holds only consumables (the old doll row is removed; title "Consumables"/"消耗品").
- Kappa opens only the open page (no tabs) with shared upgrades, tanks and doll overlay; gadget and
  consumable pages remain rejected.
- Generated layouts/templates/textures, lang, tags (`doll_upgrade` in
  `#gensokyolegacy:backpack_upgrade`), Patchouli guide entries and design docs were updated with the
  refactor.

## Checked and matching design
- `BackpackFluids.fill`/`forFill` lock and same-fluid checks for pipe/hose paths.
- Tank capacity formula `64000 << clamp(count, 0, 12)` does not overflow.
- Tank lock toggle / swap actions move fluid + lock together; delete clears fluid and keeps the lock.
- `BackpackSlot.tryRemove` clamps manual pickup to item max when stacking is installed.
- `BackpackItemHandler` composite mapping to consumable/open handlers.
- Tank columns and doll-overlay cells are hidden from menu slot input/output and automation at every
  tank count/doll-upgrade state.

## Slot verification and hover hints

- Shared upgrade slots hold one item each: `BackpackUpgrades.canSet` rejects counts other than one,
  `BackpackSharedUpgradeHandler` stops merging and inserts one unit at a time, and `SharedUpgradeSlot`
  reports max stack 1 on both sides. Older saves trim stacked upgrades to one item on load.
- `BackpackUpgrades` validation is now static over a `View`. `ClientUpgradeMirror` in `BackpackMenu`
  runs the same transition checks on the client from synced upgrade slots and data-slot flags for
  stacking, doll occupancy and oversized content, plus synced tank amounts/count/capacity. Content
  slots use the synced stacking flag so max stack and take limits match the server without waiting
  for correction packets.
- Tank tooltips show fluid name, amount and capacity (or empty-tank capacity plus a fill/drain
  hint). Empty shared upgrade slots and empty doll slots show usage hints; config-button tooltips
  still take precedence.
