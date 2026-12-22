# Backpack gadgets, shared upgrades and fluid tanks

Four more items join the backpack. Gadgets (`iron_dragonfly`, `kappa_magnet`, `air_tank`) stay on the
handle; shared upgrades (`stacking_upgrade`, `fluid_tank`, `fluid_stacking_upgrade`) live with the
contents in `BackpackStorage`. The two sets have separate pages. `backpack_hose` moves fluid between
the world and the tanks of a worn backpack. No new art yet: upgrades borrow `item/kappa_magnet.png`
and the hose borrows `item/debug/debug_wand.png`.

## Two rows, two pages

`BackpackPage.GADGET` keeps the original nine active slots plus the nine hidden reserved fuel slots;
its predicate is `#gensokyolegacy:backpack_gadget` and the row is still an item component on the
handle (or the placed block), so aliases share contents but not gadgets. `BackpackPage.UPGRADE` is
new: nine slots bound to `BackpackStorage.upgrades`, accepted by `#gensokyolegacy:backpack_upgrade`.
It is shared, so a placed block and every copy of the item see the same upgrades.

Nitori has five tabs (open, secured, gadgets, consumables, upgrades); Kappa has its own two-tab group
(open, upgrades) and never shows the gadget or supply pages. `BackpackPage.allowed(BackpackKind)`
enforces the same rule on the server when a tab click asks to switch pages.

The shared row is edited through `BackpackSharedUpgradeContainer` in place, slot by slot. The gadget
row keeps the buffered `BackpackUpgradeContainer` because component values are immutable.

## Stacking

`stacking_upgrade` lets open, secured and consumable slots hold 64 of any item. The menu slots take a
`BooleanSupplier` that reads `BackpackStorage.getUpgrades()` on every query, so installing the
upgrade with the menu already open works immediately — a cached boolean at menu construction did not.
Vanilla insert and quick-move use the slot's `getMaxStackSize(ItemStack)`, overridden to 64;
`tryRemove` still caps a pickup at the item's own limit, so clicking 64 ender pearls picks up 16.
`BackpackItemHandler` and `BackpackStorage.insertOpen` read the same shared flag for automation.

## Fluid tanks

Every fluid tank upgrade item unlocks one tank, numbered left to right; the upgrade's own slot no
longer decides which tank it is. One tank holds one fluid, and no two tanks of one backpack hold the
same fluid: a fill prefers a tank already holding it and only uses an empty one when no other tank of
that backpack does. Base capacity is 64000 mB.

`fluid_stacking_upgrade` doubles every tank: cap = `64000 << count`, clamped to avoid overflow. It
is global rather than assigned per tank, so removing one is checked against every tank. Removing a
fluid tank drops the rightmost tanks, so those must be empty first; removing a stacking upgrade that
would leave any tank above the smaller cap is refused too. Both gates live on the menu slot and in
`BackpackSharedUpgradeContainer`, so swaps and shift-clicks cannot bypass them.

Tanks are drawn in the open-storage region, one 1x6 column each. The rightmost N columns belong to
the N installed tanks; the left 9-N columns stay item slots. Items in columns taken by new tanks are
merged into the remaining slots and the overflow is returned to the player or dropped. The item
handler disables the same rightmost columns (`r*9+9-x` through `r*9+8` for every row `r`), so hoppers
cannot insert into or extract from a tank column. `BackpackItemHandler` is only a composite: it maps
indices to an `OpenSectionHandler` and a `ConsumableSectionHandler`, each owning its own rules; Kappa
composes the open handler alone. Each fluid
column is, top to bottom, an input slot, three rows of fluid rendering, an output slot and a 18x18
config panel with four 9x9 buttons: delete the fluid, lock the tank to its current fluid (the lock
survives emptying), and swap the tank with its left or right neighbour — those two move the stored
fluid and lock, not the upgrade items. An empty container in the input slot is filled from the tank;
a filled one is emptied into it; either result moves to the output slot through
`FluidUtil.tryFillContainer` / `tryEmptyContainer` over `BackpackTankHandler`. The delete button
discards the remainder that no container could take. Fluid id, amount and lock id reach the client
as data slots per tank, alongside the tank count and shared capacity.

`BackpackFluidHandler` exposes the active tanks through `Capabilities.FluidHandler` on both backpack
items and placed block entities. It reuses the same fill/drain rules as the hose and the container
slots, so pipes see locks and the one-fluid-per-tank rule.

Two passive consumers read the same tanks: one millibucket of water puts out the wearer's fire, and
an iron dragonfly with nothing burnable in its reserved row burns one millibucket of lava for 20
ticks of flight. Item fuel still wins; the 20-ticks-per-mB rate is fixed rather than using
`dragonflyPowerFactor`.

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
