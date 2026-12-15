# Grill — Mystia's Stock and Party Food

The grill holds three food stacks on its top face. A player can fill any free slot for free; Mystia can
fill a slot as *stock*, which is bought instead of taken. It is also a party food container, but only
the free slots count: a priced slot is a shop shelf, not a dish on the table.

## Price data map

`data_maps/item/mystia_grill_price.json`, registered as `GLMeta.MYSTIA_GRILL_PRICE`, keyed by item.
Entries take this shape:

```json
"minecraft:cooked_beef": { "coins": 8, "items": 1 },
"minecraft:bread":       { "coins": 1, "items": 3 }
```

`GrillPrice(coins, items)` is the rate, so both directions are expressible:

| entry | means |
| --- | --- |
| `8 / 1` | 8 coins for 1 item |
| `1 / 3` | 1 coin for 3 items |

An item with no entry is not sold by Mystia. The shipped list holds her own menu:

| item | coins | items |
| --- | --- | --- |
| `grilled_mushroom` | 1 | 4 |
| `grilled_squid` | 1 | 3 |
| `grilled_lamprey` | 1 | 2 |

The three grilled foods have no recipe; she is the only source.

## Placement and payment

`GrillBlockEntity.placeOffer(slot, stack, price)` stores `price.items()` copies of the item in the
slot (capped by the item's max stack size) and records `price.coins()` and `price.items()` in the
parallel `prices` and `offerItems` arrays. It refuses an occupied slot, so Mystia never replaces what
is already there.

Player placement through `GrillBlock.useItemOn` goes through `place`: an empty slot takes one item, a
slot holding the same item gains one up to the max stack size, and a slot holding a different item, a
full stack, or Mystia's stock refuses the click without consuming the held food.

`useWithoutItem` calls `GrillBlockEntity.buy`. A priced slot that holds fewer items than
`offerItems` advertises is not sold (`gensokyolegacy.grill.short_stock`); otherwise the recorded coins
are paid through `CoinPurse` (`gensokyolegacy.grill.not_enough` when the player is short) and the
whole slot stack is handed over.

Priced stock is excluded from `getContainers`, so breaking the grill cannot bypass the counter. Free,
player-placed food still drops as before.

`GrillRenderer` treats a slot's stack count as a pile: each copy gets a stable random yaw, a small
horizontal jitter and a lift that stops rising after eight copies, so a bundle of three and a full
stack both read as items resting on the grill. The items sit on the top face, so they take their
packed light from the block above the grill rather than from the grill block itself.

## Lit state

A grill carries `lit`, false by default. A lit grill swaps its top face to
`block/utensil/grill_top_on` and emits light 12; an unlit grill is dark. The `grill` and `grill_on`
block models are selected per facing and lit value in the generated blockstate. `animateTick` also
lets a lit grill smoke like a campfire (`CampfireBlock.makeParticles` from the block above, so the
smoke starts on the top face), and an unlit grill is silent.

Mystia lights them in two cases. On a hired party, `PartyHelperModule.begin` lights every grill of the
party when she is deployed, the same moment `CATERING` turns on; `finish` turns them off as she starts
her walk out, and `release` turns them off again when she is discarded or killed. At home, her daily
work lights the connected grills when she reaches her spot and puts them out when the work ends. A
grill is therefore warm for exactly as long as it is in use; one that was broken and replaced stays
unlit until she arrives again.

## Mystia's daily work

Mystia's own schedule replaces the default one with a night shift: `REST` at 2000 until 10000,
`Activity.IDLE` otherwise, and `Activity.WORK` from 18000 to 24000. Game time zero is 6am, so
she sleeps from 8am to 4pm, works midnight to 6am, and idles the rest.

`HomeBlockKind.GRILL` treats a `GrillBlockEntity` as a grill. `YoukaiHomeBlocksSensor` caches the ones
near her home, and `MystiaWorkTask` is registered exclusively under `Activity.WORK`; the shared
`AbstractHomeHolderTask` preconditions (a home memory in this dimension, entity within its
restriction) decide whether work may begin. The task seeds a grill with
`home.getBlockAround(HomeBlockKind.GRILL, homePos.pos())` and collects the group connected within two
blocks, so a run of grills is worked as one stall. No grill or no reachable working side means a
retry after 200 ticks rather than a task that never starts.

The working spot is the block the grill faces, falling back to any standable horizontal neighbour, and
`PartySend.isStandable` keeps it off furniture. She walks there at normal speed; if navigation drops
the target she re-issues it, and arrival is only the working block itself. A walk that never closes is
blinked onto the spot after 600 ticks. On arrival the task stops navigation, turns on
`YoukaiFlags.WORKING` and lights every grill in the group.

The task lasts the whole shift rather than `Behavior`'s 60-tick default, so she keeps working until a
requirement fails (no home or grill, or a blocked working block) or the schedule leaves `WORK` at 6am.
While she works, the task holds her on the spot (zeroed movement and a position snap on a shove) and
turns her body and head to the grill. Every 40 ticks it fills **empty** slots only: for each connected
grill it takes a random entry from `mystia_grill_price` and calls `GrillBlockEntity.placeOffer`, so the
slot carries the item, its price and the advertised amount. Occupied slots are never replaced, whether
they hold player food or an earlier offer, and a successful placement plays the main-hand swing.
`WORKING` is synced and drives `MystiaEntity.isWorking`, the work outfit and the `work_start` → `work`
animation, so the outfit and clip start only at the grill, not during the walk.

When the activity ends or the home or grill disappears, the task clears `WORKING`, unlights the group,
stops navigation and delays the next search by 200 ticks. A watchdog in `customServerAiStep` also
clears a saved `WORKING` flag whenever the current activity is not `WORK`, so a reload at night does
not leave her in the work outfit until morning. Hired party duty is separate: the helper module still
lights the party grills and places free dishes, never priced ones.

## Hover hint

`GrillOfferOverlay` is registered above the crosshair in `GLClient`. When the crosshair is on the top
face of a grill it resolves the slot through `GrillBlock.slotAt`, reads the synced stack, price and
advertised amount from the block entity, and draws a two-line tooltip: the item icon with its count
next to the item name, then `gensokyolegacy.grill.price`, the coins and the amount they buy. The block
entity's `stacks`, `prices` and `offerItems` are `@SerialField`s, so the client mirror has them without
a packet of its own.

## The grill as party food

`GrillFood` is a `ContainerFoodHandler`. It reports one entry per item id among the **free** slots
(`prices[i] <= 0`), with `serves` set to the total count of that item across free slots, and it consumes
one free item per serving. A priced slot is invisible to the party: the planner neither counts it nor
lets a guest take it for free.

Grills are furniture, so the same walk that finds tables and seats finds them: a grill within the
furniture box of any table, seat or grill is in the party, and it extends the walk in turn, so a run
of grills stays one party. They need not touch the table, and one across the room is out. Every grill
the walk reaches is appended to the spread and counted like any other container, and
`PartyArea.grillComponent()` returns them sorted. Mystia needs three of them to set up her stall;
they do not have to touch each other.

## Mystia's party aid

Mystia never joins a party as a guest — `PartySend.plan` skips her type before the taste check. She
can instead be **hired** through her quest (`mystia/party_aid`). The quest costs 16 coins, taken by
`StartQuestPaidAction` only when the quest actually starts, and its `started` flag is the receipt. The
`PartyAidRequirement` keeps the quest open until the party she worked at ends; `PartyAid` advances it
then, so the completion dialog can only finish it afterwards.

At send time, `PartyAid.offer` turns the hire into nine stacks of four: cooked beef, mutton, pork,
baked potato, cod, salmon, grilled lamprey, grilled mushroom and grilled squid. Both their hunger and
their appeal are added to the plan even though they are not on a grill yet: hunger to
`PartySend.Plan.capacity()`, appeal once per distinct dish as if laid out. A bare table she was hired
to fill therefore draws guests like a laid one, instead of leaving everyone at weight zero.

The party keeps only her UUID and whether any promised food is still pending; the grills, the menu in
her hands, her working spot and the walk in and out live on `PartyHelperModule`, the module she carries.
`PartyAid.deploy` first turns every grill to face away from the table, then spawns her (invulnerable,
persistent) at the same arrival distance as a guest and hands the module the job: she works from the
outer side of the middle grill — the one nearest the centre of the run — never on a grill, and turns
to face it for the whole job except while talking. While she walks in the module holds `MEM_HELPER`,
which puts her in `GLBrains.PARTY_HELPER` and keeps her from wandering off, but `HELPING` stays off so
she plays the walk clip; `CATERING` is on from the walk in, so her model wears the work outfit for the
whole job. On arrival `HELPING` turns on, and her state controller enters the work sequence through
`work_start`, holds `work`, and on the flag falling plays `work_end` once; she stands still for that
clip before the walk out starts. She counts as arrived only on the working block, so a path that stops
one block short keeps walking rather than leaving her beside the grill, and she is held on that block
while she works so a shove cannot drift her away; a walk that never closes is blinked out at a
deadline, as for a guest. Every 40 ticks the module picks a dish at random from the
ones she still carries and moves one item onto a free grill slot through `GrillBlockEntity.placeFree`,
which never touches a priced slot, and reduces the party's `aidHunger` by that item so the scanned
spread and the food still in her hands add up. Random order matters: laying the menu out in list order
would put all of the staples out before any of the grilled dishes, so an early guest would never see
the variety. Players may take that food like any other free dish.

At party end `PartyAid.finish` has her put every remaining item on the grills at once, drop any overflow
at the first grill or the anchor, and complete the quest when the host can be reached. She then walks to
a far spot drawn by `PartySend.walkOut` — the same draw a summoned guest uses — and is discarded on
arrival or after a timeout. If her chunk is unloaded at that moment the module finishes the dump, the
quest and the walk-out when she reloads. `spreadGone` stays false while promised food is still pending,
so an empty table mid-stocking is not read as the party running out, and `FindFoodTask` keeps the guests
seated and waiting for her next placement instead of arming their exits.


