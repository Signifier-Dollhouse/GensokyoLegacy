# Backpack gadgets, shared upgrades and fluid tanks

More items join the backpack. Upgrades and gadgets (`stacking_upgrade`, `fluid_tank`,
`fluid_stacking_upgrade`, `doll_upgrade`, `iron_dragonfly`, `kappa_magnet`, `air_tank`,
`mechanical_arm`) all live in `BackpackStorage.upgrades` and are accepted by
`#gensokyolegacy:backpack_upgrade`. There is one
upgrade column on the open page and no gadget page or item component. `backpack_hose` moves fluid
between the world and the tanks of a worn backpack. Backpack and upgrade textures live under
`textures/item/backpack/`; every upgrade has its own 16×16 icon except `air_tank`, which borrows
`item/backpack/kappa_magnet.png`, and the hose borrows `item/debug/debug_wand.png`.

`empty_upgrade` is the crafting base for every other upgrade, not an installable upgrade itself and
not in `#gensokyolegacy:backpack_upgrade`. Nitori sells it for 1 coin under `nitori/buy_empty_upgrade`
with `maxStock` 8 and a 24000-tick restock, so eight a day. The crafting table recipes consume one
`empty_upgrade` each:

| upgrade | added ingredients |
|---|---|
| `stacking_upgrade` | chest |
| `fluid_tank` | bucket, copper ingot |
| `fluid_stacking_upgrade` | fluid tank |
| `doll_upgrade` | white wool, mystical straw |
| `kappa_magnet` | iron ingot, redstone |
| `iron_dragonfly` | iron ingot, phantom membrane |
| `air_tank` | glass bottle, pufferfish |

## Shared upgrade column

The six shared upgrade slots sit along the left edge of the open page, bound to
`BackpackStorage.upgrades`. Gadgets are ordinary one-per-slot upgrades in that same list, so every
handle of the UUID — the worn item, a copied item, the placed block — sees the same upgrades. Nitori
has two pages (open, secured), switched by the right sidebar's storage button (row 1) and returned
from the secured page by the function button (row 0); there is no l2tabs tab strip. Kappa has no
secured page, opens the same open page with its shared upgrade column, and its sidebar storage
button stays locked. `BackpackPage.allowed(BackpackKind)` enforces the same
rule on the server when the page button asks to switch pages.

The shared row is edited through `BackpackSharedUpgradeHandler` over `BackpackUpgrades`. It sits
behind `ItemHandlerCopySlot`, so vanilla reads cached copies and writes them back through the
handler.

## Shared storage and upgrade rules

`BackpackStorage` is persistence only: serialized fields are private, and raw section/upgrade/tank
access is package-private and copy-on-write. Every feature rule is enforced by facades in
`content.attachment.backpack`: `BackpackSectionStorage` (`BackpackOpenStorage`,
`BackpackSecuredStorage`, `BackpackDollStorage`), `BackpackUpgrades`, and `BackpackFluids`.
Menus and item/fluid handlers only adapt these facades; menu slots are `ItemHandlerCopySlot`s over
`IItemHandlerModifiable` adapters (`BackpackSectionHandler`, `BackpackSharedUpgradeHandler`,
`BackpackLockHandler`) that skip no-op writes with `ItemStack.matches`.

Shared upgrade slots are fixed at six, hold one item each, and only accept
`#gensokyolegacy:backpack_upgrade`. Upgrade items never stack in these slots; `canSet` rejects a
non-empty stack whose count is not one, and the handler moves one unit at a time without merging.
The `BackpackUpgrades` facade validates every transition:

- at most four `fluid_tank` upgrades may be installed (`BackpackStorage.TANK_SLOTS = 4`);
- at most four `mechanical_arm` upgrades may be installed (`BackpackUpgrades.MAX_ARMS = 4`);
- removing tanks requires every dropped rightmost tank to be empty;
- removing the last stacking upgrade requires no oversized stack in open or secured storage;
- removing the last `doll_upgrade` moves stored dolls into the open cells the overlay covered, then
  any enabled open slot, then the player inventory or the ground;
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

## Reserved open slot

An upgrade at upgrade index `i` that uses a reserved slot designates the adjacent open storage slot
as that slot directly: open row `i`, column 0, i.e. `BackpackUpgrades.reservedSlot(i) =
i * BackpackOpenStorage.COLUMNS`. There is no separate reserved-slot storage and no reserved row in
the GUI. `BackpackUpgrades.appointedSlot(i, stack)` maps the upgrading item to that slot and is shared
by the fuel logic, mechanical arms and screen. `BackpackScreen` blits the supplied 18×18 `bp_fuel`
slot art over every active appointed open cell, behind the lock ghost/frame and item, skipping
disabled or doll-covered cells. The open slot follows the normal open-storage rules; the upgrade
reads and consumes it only while `BackpackOpenStorage.enabled(slot)` is true. Installing `doll_upgrade`
disables rows 4–5 of columns 0–3, so upgrades in slots 4 and 5 lose access to their reserved slot as
if it were empty. The reserved slot itself is never hidden or locked by the upgrade.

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

Tanks are drawn in the open-storage region, one 1×6 column each. The open grid is 9 columns by 6
rows; the rightmost N columns belong to the N installed tanks, and the left `9 - N` columns stay
item slots. The shared check is `BackpackOpenStorage.enabled(slot, tankCount, dollUpgrade)`:
columns `0 .. 8 - N` are enabled, minus columns 0–3 of rows 4–5 while `doll_upgrade` is installed. Automation and the magnet use the same check, so hoppers cannot insert
into or extract from a tank column or a doll-overlay cell. Items in newly disabled columns are
merged into the remaining slots and the overflow is returned to the player or dropped.

Open slots can also be locked to the item they hold. A locked slot accepts only its target on manual
placement, shift-click, automation and magnet insertion, but the player can still take items out;
automation extraction returns nothing from a locked slot, so locks are insertion-only to hoppers and
pipes. A lock survives emptying the slot. Locks are toggled through the open page's right-sidebar
lock mode button rather than a per-slot button, and delete mode clears a clicked slot without
removing its lock.

Each fluid column blits the supplied 18×108 `bp_tank` side sprite once over its six rows: the top
five rows are the fluid window, where fluid tiles bottom-up 16px wide without scaling (x+1, full
sprite U range, rows y+2..y+88), and the bottom row is the config panel with two 7×8 swap arrow buttons
(`bp_fluid_left_*` / `bp_fluid_right_*`) over the button boxes at x+1 and x+10, y+2: each
swaps the tank with its left or right neighbour, moving the stored fluid and lock, not the upgrade
items. Clicking the fluid area with a carried container fills that tank from it or drains it into it
when no lock/delete mode is active: `BackpackFluids.processContainer` runs
`FluidUtil.tryEmptyContainer` / `tryFillContainer` over `BackpackTankHandler` on one item of the
carried stack, replacing the carried item or shrinking the stack and returning the result to the
inventory. The screen sends `TANK_CLICK + index` as a menu button; an empty hand does nothing.

Two 16×16 buttons at the bottom of the right sidebar (x=198, rows 4 and 5) select the exclusive lock
or delete mode; they show `_1` normal, `_2` hovered, `_3` selected, and while one is active its 16×16 cursor
icon (`bp_lock_icon` / `bp_delete_icon`) is drawn on the cursor. In lock mode clicking a tank toggles
its lock (the lock survives emptying and refuses another fluid while set), and in delete mode
clicking a tank empties it through `clearTank` while leaving the lock. The swap arrows stay active in
every mode. A locked tank draws the 16×16 `bp_lock_icon` over the top of its frame and adds a
`LOCKED` line to its tooltip. Fluid id, amount and lock id reach the client as data slots per tank,
alongside the tank count and shared capacity. Hovering a tank shows the fluid name and
`amount / capacity` in mB; an empty tank shows its capacity plus the click-to-fill/drain hint.
Hovering an empty shared upgrade slot or an empty doll slot (while the doll upgrade is installed)
shows a short description and interaction hint. Config-button tooltips still take precedence over
the tank tooltip. `BackpackItemHandler` is only a composite over `OpenSectionHandler`, whose rules
live in `BackpackOpenStorage`; Kappa composes the same open handler.

`BackpackFluidHandler` exposes the active tanks through `Capabilities.FluidHandler` on both backpack
items and placed block entities. It reuses the same fill/drain rules as the hose and the container
slots, so pipes see locks and the one-fluid-per-tank rule.

Two passive consumers read the same tanks: one millibucket of water puts out the wearer's fire, and
an iron dragonfly burns one millibucket of lava for 20 ticks of flight only after its reserved slot
and locked-target item stages find no fuel. Item fuel still wins; the 20-ticks-per-mB rate is fixed
rather than using `dragonflyPowerFactor`. Fire extinguishing clears the wearer's fire ticks, so a
second worn alias of the same UUID sees no fire and spends no second millibucket.

## Gadgets as upgrades

`iron_dragonfly`, `kappa_magnet` and `air_tank` are plain items accepted by the shared upgrade tag.
Each occupies one upgrade slot; because the slots are shared, every handle of one UUID sees the same
gadgets.

- `kappa_magnet` adds 8/12/16/20/24 blocks of item pickup range for 1–5 magnets, capped at five.
  Worn scanning runs from `AbstractBackpackItem` on the server; placed backpacks tick from
  `BackpackBlockEntity`. Both read `BackpackMagnet` over shared storage and insert into enabled open
  slots with `BackpackOpenStorage.insertAnywhere`.
- `air_tank` charges one unit per tick out of water up to `airTankCapacity` (server config, default
  300). In water each unit adds one tick of air supply, never past `getMaxAirSupply`, and only while
  the supply is short. The charge remains a `long` component on each handle, copied into the block on
  placement and back on break, so two worn aliases do not share one reserve.
- `iron_dragonfly` grants creative flight while its per-handle charge is positive. Its reserved open
  slot is the adjacent cell `i * 9`; fuel priority is that slot's burnable item, then open-storage
  items matching a burnable lock target of that slot, then lava in a tank. The generic charge is the
  `gensokyolegacy:flight_power` long component; a separate `gensokyolegacy:flight_enabled` Unit
  component is the client-visible marker for the flight attribute and render layer. The item tick
  reconciles only the marker with shared storage and consumes one shared fuel unit per refuelling
  handle, so multiple flyers each spend their own per-handle power. Removing the dragonfly clears the
  marker but keeps leftover power, so re-installing it does not consume fuel again; the placed block
  carries both the power value and the enable marker across placement and breaking.

## Mechanical arm

`mechanical_arm` is a plain upgrade item accepted by `#gensokyolegacy:backpack_upgrade`, capped at
four per backpack in `BackpackUpgrades.canSet`. Like the dragonfly, upgrade index `i` appoints open
slot `i * 9` through `BackpackUpgrades.appointedSlot`; for an arm that slot is its reference weapon
slot. A doll overlay that disables the cell loses access as if the slot were empty.

Worn ticking runs through `BackpackMechanicalArm.tickWorn`, called from `AbstractBackpackItem` for
the chest slot and Curios. Shared storage is resolved per worn handle, and only the primary worn
handle for a UUID attacks (chest slot first, then first matching Curios stack), so two aliases do not
swing twice. Living `Mob`s whose target is the wearer, within 4.5 blocks (1.5× attack range) and in line of
sight, are sorted nearest first; installed arms take turns picking from that list by ordinal, so
arms spread over different mobs when several are present and reuse them once all are assigned.
Only assigned targets within the 3-block attack range trigger pulses and strikes, so approaching
mobs are aimed at before they enter attack range. Each arm's attack interval is the reference
weapon's vanilla attack cooldown
(`ceil(1 / ATTACK_SPEED * 20)` with that weapon's mainhand modifiers applied, bare-handed if empty),
clamped to a minimum of 20 ticks. Installed arms are staggered by a 5-tick phase shift according to
their ordinal among installed arms: arm `k` strikes when `gameTime + k * 5` is a multiple of its
interval. Its active bit is set only for the 5 ticks leading up to that strike
(`phase >= interval - 5`), so the clip extends before the hit and retracts immediately after it
instead of matching while the target persists.

An empty or disabled reference slot means the arm strikes bare-handed. For both the interval
lookup and the strike, the arm temporarily swaps the wearer's mainhand attribute modifiers to the
reference weapon's mainhand modifiers, then restores the original ones. On a strike the reference
weapon stack is read in place through `BackpackOpenStorage.liveStack` (so durability writes save),
placed into the wearer's mainhand with `setItemSlot`, and the attack strength ticker is saved, set
to full for the weapon's attack speed, and restored after `player.attack(target)` so the arm swing
does not consume the wearer's own cooldown. `player.attack` runs the vanilla player attack path:
mainhand damage/enchantments, `hurtEnemy`, `postHurtEnemy` (so a sword costs 1 durability and a
digger 2), `EventHooks.onPlayerDestroyItem` when the stack breaks, and clearing the empty slot after
restoring the original mainhand. The original mainhand item and its modifiers are restored in a
`finally` block even if the target interaction is cancelled or the weapon breaks.

The client-visible state is the packed `gensokyolegacy:arm_state` int component on the worn handle:
six bits installed, six bits holding (reference slot non-empty), and six bits active, each keyed by
upgrade slot index. The server writes it only on change and removes the component when no arm is
installed, so server-side storage never reaches the client. A second component,
`gensokyolegacy:arm_items`, carries a list of reference item copies (count 1, keyed by upgrade slot)
synced only when an item changes, so the client can draw the held weapon without reading storage.
A third, `gensokyolegacy:arm_targets`, carries the target entity ids keyed by upgrade slot. The
server updates the target ids only when assignments change, and `MechanicalArmLayer` aims each arm at
that live entity each frame using interpolated positions. Per-arm mount yaw/pitch is lerped toward
the desired aim, including back to the side mount yaw when no target remains, so losing or changing
a target never snaps. The mount rotation is locked while the arm's animation clip is advancing
(`stickout` or `takeback`) and only updates once the clip holds its last frame.
`MechanicalArmRenderer` reads the visible worn backpack and draws every installed bit with geckolib's
`GeoRenderer` pipeline: `textures/geo/mechanical_arm_hold.png` when the holding bit is set, otherwise
`textures/geo/mechanical_arm_empty.png`. `MechanicalArmLayer` delegates the third-person pass to it.
Up to four arms mount two per side around the backpack at local x ±0.49, y 0.23 / 0.53, z 0.50, with
`scale(1, -1, -1)`; aimed arms replace the ±90° side yaw with a yaw/pitch derived from the target
direction in the wearer's body frame. Installed arms are ordered by upgrade slot and alternate side
before moving up. Each arm has its own animation key (`wearer UUID hash * 31 + upgrade slot`) on a
keyed `SingletonAnimatableInstanceCache`, so the timelines stay independent; it plays the supplied
`stickout` clip while its active bit is set and `takeback` otherwise, holding the last frame between
pulses. `MechanicalArmHeldItemLayer` is a `BlockAndItemGeoLayer` on the `Hand_02` palm bone that
draws the arm's `arm_items` stack with the third-person right-hand display context, leaving the item
upright in the palm plane; the first-person pass adds a 180° Z rotation so the weapon is not held
upside down in view space.

Every frame first person draws the same rig through `MechanicalArmFirstPersonRenderer` on the first
`RenderHandEvent` (the frame guard is reset on `RenderFrameEvent.Pre`). It skips when the camera is
not the player, the player is invisible, or the player is scoping. Mounts sit in view space at
x ±0.49, y -0.35 / -0.65, z +0.50 behind the camera, so the folded `takeback` clip stays out of
view and the extended `stickout` arm reaches forward into the frame. Aim direction is the target
center minus the interpolated camera position, rotated into view space by the camera rotation's
conjugate and then offset by the mount position; the same lerp, clip lock, texture, held item and
animation keying apply as in third person.

## Doll upgrade

`doll_upgrade` is a shared upgrade item accepted by `#gensokyolegacy:backpack_upgrade`. While one is
installed, the open page overlays eight supplied `bp_doll` `DOLL` slots on the bottom-left 4×2 cells of the
9×6 open grid (columns 0–3 of rows 4–5), on top of the open slots there. Those cells are disabled for
open storage, and `BackpackDollStorage` only exposes its eight slots while the upgrade is installed.
Installing the upgrade relocates any open items out of those cells; removing the last `doll_upgrade`
moves each stored doll into the open cell it covered (falling back to any enabled open slot, then the
player or the ground) and frees the cells for ordinary open storage. Doll slots are not affected by
the stacking upgrade.

## Hose

`BackpackHose` works like a bucket: aiming at a source fills a tank and removes the source, aiming
at a block face places fluid from a tank. It reads worn backpacks the way supply does (chest slot,
then visible Curios slots), deduplicated by UUID. Sneak-right-click cycles the selected tank;
filling selects the tank it used, so repeated dumping keeps the same fluid. The selection is an
`int` component on the hose, not backpack state.
