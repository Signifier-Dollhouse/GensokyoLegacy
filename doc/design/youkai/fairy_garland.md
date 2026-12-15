# Plain fairy garland

> **Status:** implemented. `PlainFairyEntity.hasGarland()` is the synced cosmetic bit,
> `FairyGarlandModule` the flower count, `FairyFindFlowerTask` the errand, and
> `FairyGarlandTask` the hand-over.

A plain fairy either spawns wearing a garland (10%) or spends her free time making one. The
garland is the crown painted into the `_flower` sheet; without it she uses the bare sheet. It
needs no extra geometry. A fairy who gives her garland away is bare again and starts over.

## Gathered, not rolled

`FairyGarlandModule` keeps the count in NBT, so a fairy that unloads mid-errand keeps her
progress. Each collection:

1. destroys the flower (it is consumed into the crown, not dropped);
2. starts the gather cooldown before the next flower;
3. adds one to the count, and at the target clears the count and sets `hasGarland`.

A meal of any kind calls `FairyGarlandModule.onFed()`, which raises the scan rate for 1200 ticks
(one minute). Being fed is what makes a fairy efficient, not what makes her garlanded.

The pacing is server config, section `fairy_garland`:

| default | key in `GLModConfig.SERVER` | meaning |
| --- | --- | --- |
| 8 | `fairyFlowersToGarland` | flowers per garland |
| 200 | `fairyGatherCooldown` | ticks after one flower before the next search |
| 200 | `fairyFlowerTimeout` | ticks without a flower before the grass fallback |
| 3 / 30 | `fairyScanRate` / `fairyBoostedScanRate` | columns sampled per tick, normal / fed |
| 1200 | `FED_BOOST` (constant) | ticks of the fed scan rate |

## Finding a flower

`FairyFindFlowerTask` samples columns in a 32 by 32 square around the fairy. A sample asks the
`MOTION_BLOCKING_NO_LEAVES` heightmap; flowers do not block motion, so the first free cell is
where the flower stands. The check is at that cell, and the block below it is the ground.

The first flower found becomes a walk target. The walk is issued once: exclusive behaviors never
run side by side, so nothing else on her board writes over it, and arrival is a distance test
rather than a navigation event. On arrival she swings, and a few ticks in the flower is destroyed
and counted. The upper half of a tall flower is taken down with the lower.

After `fairyFlowerTimeout` ticks without a flower she stops looking for flowers and looks for a
grass block instead: the ground at the heightmap column, with air above it. The clock is real
time, kept in `FairyGarlandModule.tickServer`, so a fairy who spends most of it strolling still
reaches the fallback in ten seconds by default. Reaching the grass plays the same swing with bone
meal in her hand and calls `BoneMealItem.applyBonemeal`. That resets the clock so the flowers it
grows get a fresh search. The grass fallback is a way to make flowers, not a count of its own.

## Giving it away

`FairyFeedModule.offerGarland` still rolls one welcomed meal in four, but now only a fairy already
wearing a garland rolls. The offer memory is just an intent; `FairyGarlandTask` checks the garland
again when it starts and on every tick, and consumes it only when the hat actually lands on the
player's head. A player whose head is already covered, or who walks out of range, leaves the
fairy still wearing hers.
