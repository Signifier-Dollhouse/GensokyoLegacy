# Donation Box

A donation box accepts coins only inside the structure named by its `donation_box` block data map. The
data map also carries the weighted rewards, so a box placed in any other structure (or none) is inert.

## Shape

The box spans three cells: `part=middle` holds the block entity and draws the whole model, while
`part=left` and `part=right` are invisible and only add collision. Each part's collision is a single
one-block box in whole pixels, reaching 4 pixels into each side cell along the long axis for the
shrine box and 9 for the myouren one, which also overflows the short axis by one pixel each way. The
side states forward `useItemOn` and `entityInside` to the middle. `updateShape` breaks all three when
one is removed, and the loot table drops the item only for `part=middle`, so a survival break or an
explosion yields one item and a creative break yields none.

## Data map

`data/<namespace>/data_maps/block/donation_box.json`, keyed by block:

```json
{
  "values": {
    "gensokyolegacy:donation_box": {
      "structure": "gensokyolegacy:hakurei_shrine",
      "effects": [
        { "effect": "gensokyolegacy:looting", "level": 1, "weight": 1 },
        { "effect": "gensokyolegacy:spiritual", "level": 1, "weight": 1 },
        { "effect": "minecraft:resistance", "level": 1, "weight": 1 }
      ]
    }
  }
}
```

`level` is the effect level as shown to the player and stored one amplifier lower. `weight` is the
share of the draw; entries with weight 0 never come up. Durations are not part of the data map:
`donationEffectDuration` and `donationRegenDuration` in the server config own them.

## Credit

`CharacterAttachment` keeps one credit counter per structure id. Each coin is one credit and each
coin stack is `GLItems.COIN_STACK_VALUE` (8). When the counter reaches `CREDIT_COST` the box spends
that much and rolls one effect from its data map. Leftover credit stays with the player.

A roll skips effects the player already has at the same or a higher level; if every effect is
skipped, the credit stays banked until one of them expires.

Every payout also strips all harmful effects and applies regeneration III for
`donationRegenDuration` ticks; the rolled effect lasts `donationEffectDuration` ticks.

## Inputs

- **Right click with a coin or coin stack:** consumes one item and adds its value.
- **Throw a coin item entity:** `ItemEntity`'s thrower is the player. The box's collision lid sits at
  15/16, so a coin that lands on it overlaps a part cell; `DonationBoxBlock.entityInside` consumes
  the whole stack, from a side part through the middle. No tick scan is involved.
- **Coin danmaku:** `CoinDanmakuBulletEntity.dropCoin()` writes the shooter into the dropped item
  entity's thrower, so the same item-entity path picks it up.

`DonationBoxBlockEntity.insert()` re-resolves the home at the box position before accepting anything,
so a box moved out of its structure stops working even though it still carries its old structure key.

## Coin drop

An accepted right click plays a client-side animation. `DonationBoxBlock.useItemOn` fires a block event
through `DonationBoxBlockEntity.playInsert`, which vanilla delivers to every player within 64 blocks;
`triggerEvent` records the client's game time and `DonationBoxRenderer` falls the coin from half a
block above the lid down through it over ten ticks, flat and turning on its own axis. A coin stack
insert draws the stack icon instead. Each insert appends its own entry with a small random offset
instead of resetting a single animation, so rapid clicking drops several coins at once and none of
them jumps back to the top. Entries expire after `DROP_DURATION` ticks and the list is capped at 32.
The last frames sink through the lid, so the coin seems to go into the box and needs no fade. The
block event is used instead of a mod packet because no packet has to be registered and the range
check comes for free.
