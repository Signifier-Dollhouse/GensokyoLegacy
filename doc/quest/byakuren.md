# Hijiri Byakuren — Quest & Trade Chart

Entity: `hijiri_byakuren`, head priest of the Myouren Temple. Quest chain: `spiritual_practice` →
`devil_scroll`; the second quest unlocks a weekly processing trade for the Devil's Scroll.

**Status: implemented** (`ByakurenQDGen`). Tables below match the datagen
(`src/generated/resources/data/gensokyolegacy/gensokyolegacy/{quest,dialog_starter,trade}/byakuren/...`).
See [quest_design.md](quest_design.md) for the rules the tables below obey.

## Chats

`pickChat` draws one unlocked starter per talk. Weights: default 1, misc 30, info 100, special 1000.

| Id | Gate | Weight | Topic |
|----|------|--------|-------|
| `chat` | home-bound | 30 | humans and youkai sharing the temple roof |
| `chat_scroll` | home-bound + `devil_scroll` done | 100 | what the scroll is, and what using it costs |

`defaultDialog` supplies the home / visit / party greetings and the trade label.

## One-time Quests (soft cap 300, max cap 300)

| # | Id | Unlock | Requirements | Rewards |
|---|----|--------|--------------|---------|
| 1.1 | `spiritual_practice` | home-bound | `merit_kill` `#minecraft:zombies` ×27, `#minecraft:skeletons` ×27, `#minecraft:raiders` ×27 | exp 200, rep +20 (cap +10/max 300) |
| 2.1 | `devil_scroll` | 1.1 | nether star ×1, ghast tear ×9, blaze powder ×27 (submitted) | exp 300, rep +30 (cap +20/max 300), loot: Devil's Scroll ×1 |

`merit_kill` is a kill counter that resets to zero when the player kills a passive villager
(`AbstractVillager`) or animal (`Animal`) with no current target. Killing a provoked animal or a
zombie villager does not reset it. The reset is checked before the counter is matched, so it also
wipes a finished-but-unreported merit count.

Completion itself only records the quest as done; 2.1 becomes a new topic on the next conversation,
where accepting it starts the second quest.

## Trades

Stock = max times tradeable per refresh; Refresh = ticks until restock (20 ticks = 1 s).

| Id | Gate | Pay | Get | Stock | Refresh |
|----|------|-----|-----|-------|---------|
| `process_devil_scroll` | home-bound + `devil_scroll` done | nether star ×1, ghast tear ×9, blaze powder ×27 | Devil's Scroll ×1 | 1 | 168000 |

The trade is the repeatable recraft of the quest reward: the same bill of materials, one scroll per
game week, and only after the seal has been successfully made once.

## Devil's Scroll lock

`DevilScrollItem#isUnlocked` reads `byakuren/devil_scroll` completion. Without it the scroll refuses
to enable, an enabled scroll is shut off on the next inventory tick, and `isDevil` / `isSuperHuman`
return false so none of the active package (dash, lasers, jump, knockback, fall immunity) fires. The
item's passive hand attributes still apply, because those are not an effect trigger.
