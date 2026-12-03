# Mystia's Fishing Rod

A fishing rod sold by Mystia Lorelei. It never catches junk or treasure: every pull is a fish, and
it bites in half the time.

> **Status:** implemented.
> **Package:** `content/item/tool/MystiaFishingRodItem.java`, catch handling in `event/FishingEventHandlers.java`,
> wait halving in `mixin/FishingHookMixin.java`.
> **Related:** Mystia's `sell_mystia_fishing_rod` trade is the only source.

## Catch rule

Vanilla rolls `minecraft:gameplay/fishing`, a table of junk, treasure and fish. The rod rolls that
same table again until a roll contains an item in `#gensokyolegacy:mystia_fishing_rod_valid`, for at
most five rerolls. If every reroll misses, it rolls `minecraft:gameplay/fishing/fish` instead, which
is all vanilla fish.

The tag is `#minecraft:fishes` plus the crabs that Youkai's Feasts injects into the full table
(`youkaisfeasts:crab`, and `youkaishomecoming:crab` for the older mod id); the `raw_lamprey` it
injects is already in `#minecraft:fishes`, and so is our own `lamprey`. Rerolling the full table
rather than reading `fishing/fish` directly is what lets those modded fish appear: their loot
modifiers run on every reroll.

Our `lamprey` is injected by its own modifier only when Youkai's Feasts and Youkai's Homecoming are
absent; see `lamprey.md`.

## Bite time

A cast by this rod counts its wait down faster: the hook carries an integer fast-bite factor (1 for
this rod), set at cast time, and while `timeUntilLured` is above 20 ticks the hook loses that many
extra ticks per tick. The long part of the wait therefore runs at roughly double speed, while the
last 20 ticks play out normally. This is private vanilla state, so a small mixin in
`mixin/FishingHookMixin.java` does the decrement at the head of `FishingHook#catchingFish`; because
the factor sits on the hook, switching items mid-fish keeps the bonus and the mixin never has to
guess from the held stack.

## Reel-in note

Retrieving with the rod in hand plays a note block pling at the hook: `NOTE_BLOCK_HARP` plus a
`ParticleTypes.NOTE` whose colour matches, both drawn from a random note 0–24 so the pitch changes
every retrieve. The mixin fires at the return of `FishingHook#retrieve`, server-side, and only while
the retrieving stack is this rod.

## Why the event cancels

`ItemFishedEvent#getDrops` is a copy of the list vanilla will spawn, not the list itself, so clearing
it does nothing. The handler therefore cancels the event and spawns the replacement drops with the
same launch motion, experience orb and `FISH_CAUGHT` stat that `FishingHook#retrieve` uses. The rod
still takes its normal damage, because cancellation keeps the event's rod damage.

The handler only acts while the player holds the rod in either hand; a vanilla rod retrieving a hook
cast by this one is left alone.
