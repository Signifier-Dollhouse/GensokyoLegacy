# Mystia's Fishing Rod

A fishing rod sold by Mystia Lorelei. It never catches junk or treasure: every pull is a fish.

> **Status:** implemented.
> **Package:** `content/item/tool/MystiaFishingRodItem.java`, catch handling in `event/FishingEventHandlers.java`.
> **Related:** Mystia's `sell_mystia_fishing_rod` trade is the only source.

## Catch rule

Vanilla rolls `minecraft:gameplay/fishing`, a table of junk, treasure and fish. The rod rolls that
same table again until a roll contains an item in `#minecraft:fishes`, for at most five rerolls.
If every reroll misses, it rolls `minecraft:gameplay/fishing/fish` instead, which is all vanilla
fish.

Rerolling the full table rather than reading `fishing/fish` directly is what lets modded fish appear:
a mod usually injects its fish into the full table with a loot modifier (Youkai's Feasts replaces
catches with lamprey and crab that way), and those modifiers run on every reroll.

## Why the event cancels

`ItemFishedEvent#getDrops` is a copy of the list vanilla will spawn, not the list itself, so clearing
it does nothing. The handler therefore cancels the event and spawns the replacement drops with the
same launch motion, experience orb and `FISH_CAUGHT` stat that `FishingHook#retrieve` uses. The rod
still takes its normal damage, because cancellation keeps the event's rod damage.

The handler only acts while the player holds the rod in either hand; a vanilla rod retrieving a hook
cast by this one is left alone.
