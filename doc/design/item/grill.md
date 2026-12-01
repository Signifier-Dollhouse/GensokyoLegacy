# Grill — Mystia's Priced Stock

The grill holds three food stacks on its top face. A player can fill any free slot for free; Mystia can
fill a slot as *stock*, which is bought instead of taken.

## Price data map

`data_maps/item/mystia_grill_price.json`, registered as `GLMeta.MYSTIA_GRILL_PRICE`, keyed by item.
The shipped list is empty for now; entries later take this shape:

```json
"minecraft:cooked_beef": { "coins": 8, "items": 1 },
"minecraft:bread":       { "coins": 1, "items": 3 }
```

`GrillPrice(coins, items)` is the rate, so both directions are expressible:

| entry | means |
| --- | --- |
| `8 / 1` | 8 coins for 1 item |
| `1 / 3` | 1 coin for 3 items |

An item with no entry is not sold by Mystia.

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
stack both read as items resting on the grill.

## Hover hint

`GrillOfferOverlay` is registered above the crosshair in `GLClient`. When the crosshair is on the top
face of a grill it resolves the slot through `GrillBlock.slotAt`, reads the synced stack, price and
advertised amount from the block entity, and draws a two-line tooltip: the item icon with its count
next to the item name, then `gensokyolegacy.grill.price`, the coins and the amount they buy. The block
entity's `stacks`, `prices` and `offerItems` are `@SerialField`s, so the client mirror has them without
a packet of its own.

## Pending

Mystia's AI that picks a priced item and calls `placeOffer` is not implemented yet; the data map and
block API are in place for it.
