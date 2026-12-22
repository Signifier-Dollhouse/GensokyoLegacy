# Sewing Machine

A table-top decoration on the magic table that opens a crafting-table-like window: a 3x3 grid,
three extra slots (thread, prototype, hexbrew) and a result slot, matched by its own recipe type.

> **Status:** implemented.
> **Package:** `content/block/functional/sewing/`.
> **Related:** `doc/design/doll/item.md` §3 (repair), `doc/design/item/nitori_backpack.md` (copies).

## 1. The block and the window

`SEWING_MACHINE` is a `SewingMachineBlock` (a `TableDecoBlock`) and therefore follows the magic
table's placement rules: only above a magic table, and it drops when the table is removed. The block
opens the menu itself in `useWithoutItem`; the block entity would also be a `UseWithoutItemBlockMethod`
but the delegate takes the first non-passing method, so the block's own handler wins.

The window is a `BaseContainerMenu` with a `SpriteManager` layout in
`data/gensokyolegacy/l2core/menu_layout/sewing_machine.json` (176x170, texture
`textures/gui/container/sewing_machine.png`):

| menu index | slots | content |
| --- | --- | --- |
| 0-35 | player inventory | |
| 36-44 | 3x3 grid | the sewing pattern |
| 45 | thread | thread, filtered by `#gensokyolegacy:sewing_thread` |
| 46 | prototype | optional sample, never consumed |
| 47 | hexbrew | optional hexbrew bottle, consumed and its crafting remainder (glass bottle) returned to the player inventory |
| 48 | result | computed, not persisted |

The result is recomputed on every input change by `SewingMachineMenu#updateResult` and pushed to the
client with a slot packet; taking it runs `consume` (one item from every non-empty grid slot, plus
the thread cost and one hexbrew when the recipe defines one). `SewingMachineBlockEntity` stores only
the 12 input slots and implements `Container`, so the delegate block drops the grid and the slots on
break. The screen dims a ghost mystical thread in the empty thread slot, the one place the slot rules
are visible in game; the hexbrew bottle beside the slot row is painted into the new sprite.

When no recipe matches, `updateResult` rescans for a recipe whose grid alone fits
(`matchesGrid`), picks the one with the fewest unmet extras and puts its `getResultItem` in the
result slot. That dummy is drawn dimmed like the ghost thread, cannot be taken (`mayPickup` and the
quick-move guard both check the synced `Missing` state) and answers the hover tooltip with the
reason: missing, wrong or insufficient thread (with the cost), a missing/wrong prototype, or a
missing/wrong hexbrew. As long as the prototype slot passes its ingredient the dummy is the real
`assemble`, so a dyed or repaired doll previews correctly; a missing or wrong prototype falls back
to `getResultItem`, because an assemble such as `BackpackCopyRecipe`'s reads that very prototype.
The `Missing` state and the thread cost ride two data slots; the missing input slot is outlined in
red and answers the same tooltip, so the hint shows wherever the player looks. Taking a real result
clears the state through the next `updateResult` after `consume`.

Every layout comp must spell out `rx` and `ry`, even for a single slot: l2serial resets primitive
fields missing from the JSON to zero, so an omitted `rx` silently adds no slot at all.

## 2. The recipe type

`AbstractSewingRecipe` extends `BaseRecipe` over `SewingInv`, a record view of the twelve slots.
`SewingInv#grid` returns the nine grid stacks; `thread()`, `prototype()` and `hexbrew()` the three
extras. The concrete recipes are `@SerialClass` because l2serial walks the class hierarchy only
while every class is annotated: an unannotated concrete class would serialize no fields at all,
leaving only `type` in the JSON. `ShapedRecipePattern` is serialized by l2serial through the
`CodecHandler` registered in `GLMeta`.

`AbstractShapedSewingRecipe` stores a `ShapedRecipePattern` and matches with
`CraftingInput.ofPositioned(3, 3, grid)`, so a pattern smaller than 3x3 trims like vanilla.
`AbstractShapelessSewingRecipe` uses `RecipeMatcher.findMatches`, which requires the number of
non-empty grid stacks to equal the number of ingredients: each duplicated ingredient needs its own
grid slot.

Thread, prototype and hexbrew are handled in `AbstractSewingRecipe#matches`, not by the grid
matchers:

* `thread` is an `Ingredient` and `threadCount` how many are consumed. The cost is checked only
  when `getThreadCount(inv)` is positive, so a recipe can demand no thread at all.
  `getThreadCount` may read the inputs, and the menu calls it again on take.
* `prototype` is an optional ingredient; it is tested on `SewingInv#prototype` and never removed.
  `getIngredients` includes it so recipe viewers show the sample.
* `hexbrew` is an optional ingredient; it is tested on `SewingInv#hexbrew`, one bottle is consumed on
  take and its crafting remainder (a glass bottle for every hexbrew bottle) is placed back in the
  player inventory. `getIngredients` includes it too.

JEI reads the recipes through `SewingRecipeCategory`: shaped patterns keep their own columns and
rows, shapeless ingredients fill the 3x3 grid in order, the thread slot carries the recipe's count
and the prototype and hexbrew slots sit below it. `DollRepairRecipe` and `BackpackCopyRecipe` add a
note tooltip for the parts a slot cannot show (the health-scaled thread cost, the kept id and name).
`SewingRecipeTransferInfo` implements JEI recipe transfer: it returns the grid, thread, prototype
and hexbrew menu slots in the same order the category adds its input slots, so JEI's positional
pairing lands each item in the right slot. The inventory is the 36 player slots.

## 3. The recipes

* `sewing_shaped` (`SimpleShapedSewingRecipe`) — the plain shaped recipes.
* `sewing_shapeless` (`SimpleShapelessSewingRecipe`) — the plain shapeless recipes.
* `doll_sewing` (`DollSewingRecipe`) — the shaped doll recipe. The wool in the top grid slot picks
  the colour written to `DOLL_COLOR` (`c:dyed/<colour>`), falling back to red. It requires one
  hexbrew elixir in the hexbrew slot.
* `doll_repair` (`DollRepairRecipe`) — shapeless: a damaged doll from `#gensokyolegacy:doll`, a
  mystical straw and white wool. It costs one mystical thread per quarter of max health missing,
  rounded up (1 to 4), and a full-health doll does not match. The output is the input doll copy
  with fresh full health. This replaces the old anvil handler, which had to write the output itself
  because doll health lives in `DOLL_DATA`, not the vanilla damage value.
* `backpack_copy` (`BackpackCopyRecipe`) — shaped ` W ` / `WGW` / ` W ` (W any wool, G the gap
  portal), with `#gensokyolegacy:backpack` as the prototype and 3 mystical thread. The output is a
  kappa backpack carrying the prototype's `backpack_id` and custom name
  (`GLBackpacks#copyIdentity`), so the copy points at the same saved contents.
* `component_upgrade` (`ComponentUpgradeRecipe`) — generic shapeless recipe that adds a
  `DataComponentPatch` to a target ingredient and copies the rest of the target stack. The grid is
  the target plus the extra ingredients; the patch must actually change the target, otherwise the
  recipe does not match. The two border umbrella upgrades use it: the border umbrella and a chorus
  fruit set `border_umbrella_travel_unlocked`, or an echo shard sets
  `border_umbrella_capture_unlocked`, with 1 mystical thread. The old `BorderUmbrellaUnlock`
  component (`border_umbrella_unlock`) is still read as a fallback on existing stacks. This
  replaces the old anvil handler.

The plain recipes are the doll (shape ` W ` / `WSW` / ` W `, doll prototype, 8 mystical thread,
one hexbrew elixir, colour from the top wool), the sturdy teddy bear (brown + white wool, 2 string,
teddy prototype), the kappa backpack (chest instead of the gap portal, backpack prototype, 3
mystical thread) and the four leather armor pieces (vanilla leather patterns, 4 mystical thread,
one shield hexbrew, result carrying Protection IV). All of them live in `GLRecipeGen#sewing`; ids
get the serializer path as a prefix, so the files land under `recipe/sewing_shaped/`,
`recipe/doll_repair/`, `recipe/component_upgrade/` and so on.

## 4. Tags

* `#gensokyolegacy:doll` — doll items the repair and doll recipes accept.
* `#gensokyolegacy:backpack` — samples the backpack recipes accept.
* `#gensokyolegacy:sewing_thread` — what the thread slot accepts (mystical thread, string).
