# Party Reward Bar — one boss bar over the whole table

A party shows its progress towards everyone's top reward as a single vanilla boss bar. The bar is server-side (`ServerBossEvent`), so it needs no packet of its own: adding a player sends the add packet and later name/progress changes broadcast to the same audience. Its life is tied to the party's, not to an entity's — the guests are temporary clones that come and go, and none of them can own a bar that is meant to outlive them.

There are two forms. The **generic** one covers everyone invited; **Yuyuko** takes the bar over entirely when she is on the roster, and no other character's appeal or gate enters the calculation. In either form, a total below 1000 appeal shows no bar at all — a short party's bar would sit at zero and never move.

## 1. The progress

Each character's gift ladder is a set of appeal bands (`send.md` §4), and the highest ladder rung opens at some appeal — her **top gate**. A guest who eats past it has nothing left to reach, so counting the overflow would let one lavish guest stand in for the rest. The bar therefore caps each character before adding:

```
progress = Σ min(appeal_eaten(c), top_gate(c))  /  Σ top_gate(c)
```

The sum runs over the whole roster, except that a Yuyuko party sums over Yuyuko alone. With two invited characters, A (top gate 200) and B (top gate 1000), both served 300 appeal:

```
A: min(300, 200)   = 200   → satisfied
B: min(300, 1000)  = 300   → short
progress = 500 / 1200
```

The total needed here is 1200, above the threshold, so the bar appears. With Yuyuko invited her own 2000 gate is the only one counted, and she alone has to be served; the other guests' progress never moves her bar. A party whose total needed is 1000 or less keeps the bar hidden.

`PartyAttachment` keeps `appealByType` alongside the party-wide `appealServed`: both are credited in the same `serve(hunger, appeal, type)` call from `PartyModule.eat`, so they cannot drift, and the split survives a guest leaving mid-banquet. The gates are read once, when the bar is created, from the same loot tables the gift roll uses (`PartyGiftReader.topGate`), with the default ladder as the fallback for a character with no table of her own. A character whose ladder has no readable rung contributes 0 to both sums; a datapack that changes a ladder takes effect on the next party.

The title carries the exact figures without needing to measure the bar. Yuyuko's bar names her and reads `Yuyuko: appeal 300 / 2000`; the generic one adds how many of the invited characters have been fully rewarded — `1 / 2 satisfied, appeal 500 / 1200` for the example above. "Satisfied" here is the reward sense: the character's own appeal has reached her top gate, not the hunger sense of `PartyModule.satisfied()`.

## 2. Audience and lifecycle

The audience is the host wherever she is, plus everybody standing within `partyScanDistance` of the anchor. It is reconciled on the ticker's 1 Hz phase pass, which is already the clock for the appeal advancement trigger; `addPlayer` and `removePlayer` are idempotent, so no separate membership state is needed.

The bar is created on the first tick of an active party and removed when the party resets, when its chunk goes away, or when its level unloads. A party below the threshold still owns a bar object, but it is hidden and holds no players. Removing it sends the vanilla remove packet to everybody still watching it. The runtime registry is keyed by level and party chunk (`PartyBossBar.BARS`) — the same key as `PartyTicker.ACTIVE` — and is never serialized, because a restored party simply creates a fresh bar on its first tick.

## 3. The skin

Vanilla sends only the bar's name, progress, colour and overlay, so the client has no room for a
style id. `PartyBossBarRenderer` recognises the two `GLLang.Party` title keys instead and cancels
`CustomizeGuiOverlayEvent.BossEventProgress` for those bars only, drawing `party_bar.png` and
`party_overlay.png` from `textures/gui/sprites/boss_bar/` in vanilla's place. The name is drawn by
the same renderer, at the same height, so a party bar keeps vanilla's spacing among other bars.
