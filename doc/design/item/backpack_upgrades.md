# Backpack gadgets, shared upgrades and fluid tanks

More items join the backpack. Gadgets (`iron_dragonfly`, `kappa_magnet`, `air_tank`) stay on the
handle; shared upgrades (`stacking_upgrade`, `fluid_tank`, `fluid_stacking_upgrade`, `doll_upgrade`)
live with the contents in `BackpackStorage`. The two sets have separate pages and tags. `backpack_hose`
moves fluid between the world and the tanks of a worn backpack. `kappa_magnet` and `iron_dragonfly`
use their own 16×16 icons; the other added items borrow `item/kappa_magnet.png`, and the hose borrows
`item/debug/debug_wand.png`.

## Gadget page and shared open row

`BackpackPage.GADGET` keeps the original nine active slots plus the nine hidden reserved fuel slots;
its predicate is `#gensokyolegacy:backpack_gadget` and the rows stay in an item component on the
handle (or the placed block), so aliases share contents but not gadgets. The six shared upgrade
slots are bound to `BackpackStorage.upgrades`, accepted by `#gensokyolegacy:backpack_upgrade`, and
shown only in the open page's left column. They are shared, so a placed block and every copy of the
item see the same upgrades.

Nitori has three tabs (open, secured, gadgets); Kappa has no tabs, opens the same open page with its
shared upgrade column and never shows the gadget page. `BackpackPage.allowed(BackpackKind)` enforces
the same rule on the server when a tab click asks to switch pages.

The shared row is edited through `BackpackSharedUpgradeHandler` over `BackpackUpgrades`; the gadget
rows use `BackpackUpgradeHandler`, which replaces the item component or writes the placed block slot
by slot. Both sit behind `ItemHandlerCopySlot`s, so vanilla reads cached copies and writes them back
through the handler.

## Shared storage and upgrade rules

`BackpackStorage` is persistence only: serialized fields are private, and raw section/upgrade/tank
access is package-private and copy-on-write. Every feature rule is enforced by facades in
`content.attachment.backpack`: `BackpackSectionStorage` (`BackpackOpenStorage`,
`BackpackSecuredStorage`, `BackpackDollStorage`), `BackpackUpgrades`, and `BackpackFluids`.
Menus and item/fluid handlers only adapt these facades;
menu slots are `ItemHandlerCopySlot`s over `IItemHandlerModifiable` adapters
(`BackpackSectionHandler`, `BackpackSharedUpgradeHandler`, `BackpackUpgradeHandler`,
`BackpackLockHandler`) that skip no-op writes with `ItemStack.matches`.

Shared upgrade slots are fixed at six, hold one item each, and only accept
`#gensokyolegacy:backpack_upgrade`. Upgrade items never stack in these slots; `canSet` rejects a
non-empty stack whose count is not one, and both handlers move one unit at a time without merging.
The `BackpackUpgrades` facade validates every transition:

- at most four `fluid_tank` upgrades may be installed (`BackpackStorage.TANK_SLOTS = 4`);
- removing tanks requires every dropped rightmost tank to be empty;
- removing the last stacking upgrade requires no oversized stack in open or secured storage;
- removing the last `doll_upgrade` is refused while any `DOLL` slot is non-empty;
- adding a tank or installing `doll_upgrade` relocates items out of newly disabled open slots into
  remaining enabled slots, then the player inventory or the ground.

The stacking flag is read through `BackpackUpgrades`/`BackpackStacking` on every access, and the item
handler, automation adapters and menu handlers share `BackpackStacking.slotLimit`.

Validation is factored into static `BackpackUpgrades.canSet`/`canPlace`/`maxRemovable` over a
`BackpackUpgrades.View`. The server view reads saved data; the client mirror (`ClientUpgradeMirror`
in `BackpackMenu`) reads the synced upgrade slots plus data-slot flags for stacking active, doll
occupancy and oversized content, and the synced tank amounts/count/capacity. `SharedUpgradeSlot`
overrides both max-stack getters to 1 and applies the same `mayPlace`, `mayPickup` and `tryRemove`
caps on the client as on the server, so invalid placement or removal is refused before the server
correction packet arrives. Content slots use the synced stacking flag so their max stack and manual
take limit also match the server. Older saves trim any stacked shared upgrade entry to one item on
load (`BackpackStorage.onInject`).

## Fluid tanks

Every fluid tank upgrade item unlocks one tank, numbered left to right; the upgrade's own slot no
longer decides which tank it is. At most four tanks can be installed. One tank holds one fluid, and no
two tanks of one backpack hold the same fluid: a fill prefers a tank already holding it and only uses
an empty one when no other tank of that backpack does. Base capacity is 64000 mB.

`fluid_stacking_upgrade` doubles every tank: cap = `64000 << count`, clamped to avoid overflow. It is
global rather than assigned per tank, so removing one is checked against every tank. Removing a
fluid tank drops the rightmost tanks, so those must be empty first; removing a stacking upgrade that
would leave any tank above the smaller cap is refused too. Both gates live on the menu slot and in
`BackpackSharedUpgradeHandler`/`BackpackUpgrades`, so swaps and shift-clicks cannot bypass them.

Tanks are drawn in the open-storage region, one 1×6 column each. The open grid is 8 columns by 6
rows; the rightmost N columns belong to the N installed tanks, and the left `8 - N` columns stay
item slots. The shared check is `BackpackOpenStorage.enabled(slot, tankCount, dollUpgrade)`: columns
`0 .. 8 - N - 1` are enabled, minus columns 0–3 of rows 4–5 while `doll_upgrade` is installed.
Automation and the magnet use the same check, so hoppers cannot insert into or extract from a tank
column or a doll-overlay cell. Items in newly disabled columns are merged into the remaining slots
and the overflow is returned to the player or dropped.

Open slots can also be locked to the item they hold. A locked slot accepts only its target on manual
placement, shift-click, automation and magnet insertion, but the player can still take items out;
automation extraction returns nothing from a locked slot, so locks are insertion-only to hoppers and
pipes. A lock survives emptying the slot. Locks are toggled through the open page's top-right lock
mode rather than a per-slot button, and delete mode clears a clicked slot without removing its lock.

Each fluid column draws a frame elongated from the open panel's `slot` side sprite (middle rows
repeated), tiled bottom-up 16×16 unscaled fluid over the five rows, and an 18×18 config panel at the
bottom (open row 5) with two 9×9 `<` / `>` swap buttons: each swaps the tank with its left or right
neighbour, moving the stored fluid and lock, not the upgrade items. Clicking the fluid area with a
carried container fills that tank from it or drains it into it when no lock/delete mode is active:
`BackpackFluids.processContainer` runs `FluidUtil.tryEmptyContainer` / `tryFillContainer` over
`BackpackTankHandler` on one item of the carried stack, replacing the carried item or shrinking the
stack and returning the result to the inventory. The screen sends `TANK_CLICK + index` as a menu
button; an empty hand does nothing.

Two 9×9 toggles at the top-right of the open page select the exclusive lock or delete mode; while one
is active its icon is drawn on the cursor. In lock mode clicking a tank toggles its lock (the lock
survives emptying and refuses another fluid while set), and in delete mode clicking a tank empties it
through `clearTank` while leaving the lock. The swap buttons stay active in every mode. A locked tank
draws a 9×9 lock icon over its frame and adds a `LOCKED` line to its tooltip. Fluid id, amount and
lock id reach the client as data slots per tank, alongside the tank count and shared capacity.
Hovering a tank shows the fluid name and `amount / capacity` in mB; an empty tank shows its capacity
plus the click-to-fill/drain hint. Hovering an empty shared upgrade slot or an empty doll slot
(while the doll upgrade is installed) shows a short description and interaction hint. Config-button
tooltips still take precedence over the tank tooltip. `BackpackItemHandler` is only a composite over
`OpenSectionHandler`, whose rules live in `BackpackOpenStorage`; Kappa composes the same open handler.

`BackpackFluidHandler` exposes the active tanks through `Capabilities.FluidHandler` on both backpack
items and placed block entities. It reuses the same fill/drain rules as the hose and the container
slots, so pipes see locks and the one-fluid-per-tank rule.

Two passive consumers read the same tanks: one millibucket of water puts out the wearer's fire, and
an iron dragonfly with nothing burnable in its reserved row burns one millibucket of lava for 20
ticks of flight. Item fuel still wins; the 20-ticks-per-mB rate is fixed rather than using
`dragonflyPowerFactor`. Fire extinguishing clears the wearer's fire ticks, so a second worn alias of
the same UUID sees no fire and spends no second millibucket.

## Doll upgrade

`doll_upgrade` is a shared upgrade item accepted by `#gensokyolegacy:backpack_upgrade`. While one is
installed, the open page overlays eight red-framed `DOLL` slots on the bottom-left 4×2 cells of the
8×6 open grid (columns 0–3 of rows 4–5), on top of the open slots there. Those cells are disabled for
open storage,
and `BackpackDollStorage` only exposes its eight slots while the upgrade is installed. Installing the
upgrade relocates any open items out of those cells; removing the last `doll_upgrade` is refused while
any `DOLL` slot holds a doll, and otherwise frees the cells for ordinary open storage. Doll slots are
not affected by the stacking upgrade.

## Air tank

`air_tank` charges one unit per tick out of water up to `airTankCapacity` (server config, default
300). In water each unit adds one tick of air supply, never past `getMaxAirSupply`, and only while
the supply is short. The charge is a `long` component on the handle, copied into the block on
placement and back on break, so two worn aliases cannot refill one reserve twice.

## Hose

`BackpackHose` works like a bucket: aiming at a source fills a tank and removes the source, aiming
at a block face places fluid from a tank. It reads worn backpacks the way supply does (chest slot,
then visible Curios slots), deduplicated by UUID. Sneak-right-click cycles the selected tank;
filling selects the tank it used, so repeated dumping keeps the same fluid. The selection is an
`int` component on the hose, not backpack state.
