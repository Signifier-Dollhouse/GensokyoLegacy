# Dance — Design Doc

> **Status:** implemented — compiles. Not yet played in a live world, so the clip and the eight-block reach are reasoned from the data rather than observed.
> **Package:** `content/entity/characters/fairy/FairyDanceTask.java` (the behavior), `init/registrate/GLBrains.java` (the memory and the activity), `content/item/tool/ZunTrumpetItem.java` (what leaves the memory).
> **Related:** `youkai/anim.md` (the one-shot rig this deliberately does not use), `doll/control.md` §5.7 (the doll performance that shares the same tune)

## What it is

A plain fairy standing within eight blocks of a player blowing the toy trumpet stops what she is doing and dances for as long as the music lasts, plus a moment.

## 1. Pieces

| Piece | File | Job |
|---|---|---|
| `MEM_DANCE` | `GLBrains` | the player whose tune she is hearing; its presence is the whole trigger |
| `DANCE` activity | `GLBrains` | a prioritized activity of its own, so the stroll and the follow task cannot walk her off mid-phrase |
| `FairyDanceTask` | `content/entity/characters/fairy/FairyDanceTask.java` | holds her still, faces her at the player, raises the synced flag |
| `YoukaiFlags.DANCING` | `.../impl/YoukaiFlags.java` | what the renderer reads for the clip, one synced bit |
| `ZunTrumpetItem.attract` | `content/item/tool/ZunTrumpetItem.java` | leaves `MEM_DANCE` on every plain fairy in earshot, once per note |

## 2. Why an activity, not a task

The board's random behaviors (`RandomStroll`, sit, do-nothing) run *in parallel* with whichever exclusive behavior is active, so a dance task on `IDLE`/`PLAY` would still be walked around by the stroll. An activity is the only thing that switches the whole set off.

`FairyFeedTask` takes the same route for eating, and the rung follows its reasoning: **250**, between `FEAST` (200) and `TALK` (300). A dish handed over mid-dance still gets eaten; a panic (`FEAR` 100) ends the dance; a fight (0) outranks everything. A fairy has no talk module, so the TALK rung above is only there for the general case.

## 3. The eight blocks

The item scans `PlainFairyEntity` in a box inflated by 8 and then checks the true distance, once per note — every 5 ticks, in step with the tone. `DANCE_TICKS = 40` keeps the memory alive across a dropped note and two seconds past the last one, so the dance does not flicker when the player releases.

Only plain fairies: Cirno's rig has no `dance` clip, and naming a clip it does not ship would log "Unable to find animation" every frame (`anim.md`). Giving her a dance is one clip and one `stateAnimController` branch away.

## 4. The clip

`PlainFairyEntity.stateAnimController` returns the `dance` loop while the flag is set, after the sleep and flee branches and before the moving check: a dancing fairy is standing still, so the moving branch would never be reached, and a panic must win over the pose. No one-shot is involved — the flag is alive for as long as the activity is, so a looping state branch is the right fit rather than replaying a triggerable every second.

The flag is synced entity data, so it is written to the save along with the rest of them, while the brain memory behind it is not. `PlainFairyEntity.customServerAiStep` therefore clears a `DANCING` flag whose `MEM_DANCE` is gone: a world saved mid-dance would otherwise reload into a pose no task would ever end.
